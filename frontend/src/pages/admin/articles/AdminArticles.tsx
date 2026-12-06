import { TableSkeleton } from "@/components/skeletons/ContentSkeletons"
import { useState } from 'react';
import { Plus, Edit, Trash2, CheckCircle, XCircle, Archive, Calendar, FileText } from "@/components/icons";
import { ScheduleDialog } from '@/components/admin/ScheduleDialog';
import { apiMessage } from '@/lib/errors';
import { formatSchedule } from '@/lib/schedule';
import {
  Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle,
} from '../../../components/ui/dialog';
import {
  AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent,
  AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import ArticleForm from './ArticleForm';
import {
  getArticles, approveArticle, rejectArticle, archiveArticle, deleteArticle, scheduleArticle, unscheduleArticle,
} from '../../../services/article.service';
import type { Article, ArticleStatus } from '../../../types/article';
import {
  AdminPageHeader, AdminEmptyState, AdminTabs, SearchInput, StatusBadge,
  ActionButton, GoldButton,
  AdminTable, AdminTableHeader, AdminTableBody, AdminTableRow,
  AdminTableHead, AdminTableCell,
} from '@/components/admin';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { useFallbackPhoto } from '@/lib/site/content';
import { assetUrl } from '@/lib/assets';

type ArticleState = ArticleStatus | 'SCHEDULED';
type StatusFilter = 'all' | ArticleState;

/** A planned article keeps its status on the server; here it counts as scheduled. */
const stateOf = (article: Article): ArticleState => (article.scheduled_at ? 'SCHEDULED' : article.status);

const STATUS_TABS = [
  { key: 'all',       label: 'Tous' },
  { key: 'PENDING',   label: 'En attente' },
  { key: 'SCHEDULED', label: 'Programmés' },
  { key: 'PUBLISHED', label: 'Publiés' },
  { key: 'DRAFT',     label: 'Brouillons' },
  { key: 'REJECTED',  label: 'Rejetés' },
  { key: 'ARCHIVED',  label: 'Archivés' },
] as const;

export default function AdminArticles() {
  const fallbackPhoto = useFallbackPhoto();
  const [searchTerm, setSearchTerm]     = useState('');
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('all');
  const [isFormOpen, setIsFormOpen]     = useState(false);
  const [selectedArticle, setSelectedArticle] = useState<Article | undefined>(undefined);
  const [deleteTarget, setDeleteTarget] = useState<Article | null>(null);
  const [planTarget, setPlanTarget] = useState<Article | null>(null);

  const qc = useQueryClient();

  const { data: articles = [], isLoading } = useQuery<Article[]>({
    queryKey: ['articles'],
    queryFn: () => getArticles(),
  });

  const invalidate = () => qc.invalidateQueries({ queryKey: ['articles'] });

  const approveMut = useMutation({
    mutationFn: approveArticle,
    onSuccess: () => { invalidate(); toast.success('Article approuvé'); },
    onError: () => toast.error("Impossible d'approuver l'article"),
  });

  const rejectMut = useMutation({
    mutationFn: (id: number) => rejectArticle(id),
    onSuccess: () => { invalidate(); toast.success('Article rejeté'); },
    onError: () => toast.error("Impossible de rejeter l'article"),
  });

  const archiveMut = useMutation({
    mutationFn: archiveArticle,
    onSuccess: () => { invalidate(); toast.success('Article archivé'); },
    onError: () => toast.error("Impossible d'archiver l'article"),
  });

  const scheduleMut = useMutation({
    mutationFn: ({ id, at }: { id: number; at: string | null }) => (at ? scheduleArticle(id, at) : unscheduleArticle(id)),
    onSuccess: (_, { at }) => {
      invalidate();
      toast.success(at ? `Publication programmée ${formatSchedule(at)}` : 'Programmation annulée');
      setPlanTarget(null);
    },
    onError: (error) => toast.error(apiMessage(error, 'Impossible de modifier la programmation')),
  });

  const deleteMut = useMutation({
    mutationFn: deleteArticle,
    onSuccess: () => { invalidate(); toast.success('Article supprimé'); setDeleteTarget(null); },
    onError: () => toast.error("Impossible de supprimer l'article"),
  });

  const filtered = articles.filter(a => {
    const matchSearch =
      !searchTerm.trim() ||
      a.title.toLowerCase().includes(searchTerm.toLowerCase()) ||
      a.subtitle?.toLowerCase().includes(searchTerm.toLowerCase()) ||
      a.author?.first_name.toLowerCase().includes(searchTerm.toLowerCase()) ||
      a.author?.last_name.toLowerCase().includes(searchTerm.toLowerCase()) ||
      a.category?.name.toLowerCase().includes(searchTerm.toLowerCase());
    return matchSearch && (statusFilter === 'all' || stateOf(a) === statusFilter);
  });

  const count = (s: string) => s === 'all' ? articles.length : articles.filter(a => stateOf(a) === s).length;

  return (
    <div>
      <AdminPageHeader
        title="Articles"
        description="Rédaction et publication du blog de Griote Project"
        photo="writing"
        action={
          <GoldButton
            icon={<Plus />}
            onClick={() => { setSelectedArticle(undefined); setIsFormOpen(true); }}
          >
            Rédiger un article
          </GoldButton>
        }
      />

      <div className="overflow-hidden rounded-2xl bg-card">
        <div className="flex flex-col gap-2 border-b border-border px-2 sm:px-4 2xl:flex-row 2xl:items-center 2xl:justify-between">
          <AdminTabs id="articles" value={statusFilter} onChange={key => setStatusFilter(key as StatusFilter)} tabs={STATUS_TABS.map(t => ({ key: t.key, label: t.label, count: count(t.key) }))} />
          <div className="px-2 pb-3 2xl:w-72 2xl:p-0">
            <SearchInput value={searchTerm} onChange={setSearchTerm} placeholder="Titre, auteur, catégorie" />
          </div>
        </div>

        {/* Table */}
        {isLoading ? (
          <TableSkeleton rows={6} columns={3} />
        ) : !filtered.length ? (
          <AdminEmptyState
            title="Aucun article"
            description="Aucun article ne correspond aux critères."
            icon={<FileText className="h-6 w-6" />}
          />
        ) : (
          <AdminTable>
            <AdminTableHeader>
              <tr>
                <AdminTableHead>Article</AdminTableHead>
                <AdminTableHead className="hidden md:table-cell">Auteur</AdminTableHead>
                <AdminTableHead className="hidden lg:table-cell">Catégorie</AdminTableHead>
                <AdminTableHead className="hidden sm:table-cell">Statut</AdminTableHead>
                <AdminTableHead className="hidden sm:table-cell">Date</AdminTableHead>
                <AdminTableHead className="text-right">Actions</AdminTableHead>
              </tr>
            </AdminTableHeader>
            <AdminTableBody>
              {filtered.map(article => (
                <AdminTableRow key={article.article_id}>
                  <AdminTableCell>
                    <div className="flex items-center gap-3">
                      {article.cover_image_url ? (
                        <img src={assetUrl(article.cover_image_url)} alt="" className="hidden h-10 w-14 shrink-0 rounded-lg object-cover sm:block" />
                      ) : (
                        <img src={fallbackPhoto(String(article.article_id))} alt="" className="hidden h-10 w-14 shrink-0 rounded-lg bg-secondary object-cover sm:block" />
                      )}
                      <div>
                        <p className="font-medium text-sm text-foreground leading-tight">{article.title}</p>
                        <span className="mt-1.5 inline-block sm:hidden"><StatusBadge status={stateOf(article)} /></span>
                        {article.scheduled_at && (
                          <p className="mt-1 text-xs text-gold-deep sm:hidden">{formatSchedule(article.scheduled_at)}</p>
                        )}
                        {article.subtitle && (
                          <p className="text-xs text-muted-foreground line-clamp-1 max-w-[18rem]">{article.subtitle}</p>
                        )}
                      </div>
                    </div>
                  </AdminTableCell>
                  <AdminTableCell className="hidden md:table-cell">
                    <span className="text-xs text-muted-foreground">
                      {article.author?.first_name} {article.author?.last_name}
                    </span>
                  </AdminTableCell>
                  <AdminTableCell className="hidden lg:table-cell">
                    <span className="text-xs text-muted-foreground">{article.category?.name ?? '—'}</span>
                  </AdminTableCell>
                  <AdminTableCell className="hidden sm:table-cell"><StatusBadge status={stateOf(article)} /></AdminTableCell>
                  <AdminTableCell className="hidden sm:table-cell">
                    {article.scheduled_at ? (
                      <span className="text-xs font-medium text-gold-deep">{formatSchedule(article.scheduled_at)}</span>
                    ) : (
                      <span className="text-xs text-muted-foreground">
                        {new Date(article.created_at).toLocaleDateString('fr-FR')}
                      </span>
                    )}
                  </AdminTableCell>
                  <AdminTableCell className="text-right">
                    <div className="flex items-center justify-end gap-1">
                      {article.status === 'PENDING' && <>
                        <ActionButton icon={<CheckCircle className="h-3.5 w-3.5" />} title="Approuver" onClick={() => approveMut.mutate(article.article_id)} variant="success" />
                        <ActionButton icon={<XCircle    className="h-3.5 w-3.5" />} title="Rejeter"   onClick={() => rejectMut.mutate(article.article_id)}  variant="danger" />
                      </>}
                      {(article.status === 'DRAFT' || article.status === 'PENDING') &&
                        <ActionButton
                          icon={<Calendar className="h-3.5 w-3.5" />}
                          title={article.scheduled_at ? 'Modifier la programmation' : 'Programmer'}
                          onClick={() => setPlanTarget(article)}
                          variant="info"
                        />}
                      {article.status === 'PUBLISHED' &&
                        <ActionButton icon={<Archive className="h-3.5 w-3.5" />} title="Archiver" onClick={() => archiveMut.mutate(article.article_id)} variant="warning" />}
                      <ActionButton
                        icon={<Edit   className="h-3.5 w-3.5" />}
                        title="Modifier"
                        onClick={() => { setSelectedArticle(article); setIsFormOpen(true); }}
                      />
                      <ActionButton
                        icon={<Trash2 className="h-3.5 w-3.5" />}
                        title="Supprimer"
                        onClick={() => setDeleteTarget(article)}
                        variant="danger"
                      />
                    </div>
                  </AdminTableCell>
                </AdminTableRow>
              ))}
            </AdminTableBody>
          </AdminTable>
        )}
      </div>

      {/* Article form dialog */}
      <Dialog open={isFormOpen} onOpenChange={setIsFormOpen}>
        <DialogContent className="max-w-5xl max-h-[92vh] overflow-y-auto">
          <DialogHeader>
            <DialogTitle>{selectedArticle ? "Modifier l'article" : 'Rédiger un article'}</DialogTitle>
            <DialogDescription>
              {selectedArticle ? "Modifiez les informations de l'article." : 'Remplissez le formulaire pour créer un article.'}
            </DialogDescription>
          </DialogHeader>
          <ArticleForm
            article={selectedArticle}
            onSuccess={() => { setIsFormOpen(false); invalidate(); }}
            onCancel={() => { setIsFormOpen(false); setSelectedArticle(undefined); }}
          />
        </DialogContent>
      </Dialog>

      {planTarget && (
        <ScheduleDialog
          title={planTarget.title}
          current={planTarget.scheduled_at}
          pending={scheduleMut.isPending}
          onClose={() => setPlanTarget(null)}
          onSchedule={at => scheduleMut.mutate({ id: planTarget.article_id, at })}
          onUnschedule={() => scheduleMut.mutate({ id: planTarget.article_id, at: null })}
        />
      )}

      {/* Delete confirm */}
      <AlertDialog open={!!deleteTarget} onOpenChange={open => !open && setDeleteTarget(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Supprimer «{deleteTarget?.title}» ?</AlertDialogTitle>
            <AlertDialogDescription>
              Cet article sera définitivement supprimé et ne pourra pas être récupéré.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Annuler</AlertDialogCancel>
            <AlertDialogAction
              className="bg-destructive hover:bg-destructive/90"
              onClick={() => deleteTarget && deleteMut.mutate(deleteTarget.article_id)}
            >
              Supprimer
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}
