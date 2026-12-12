import { TableSkeleton } from "@/components/skeletons/ContentSkeletons"
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent,
  AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import {
  getDepots, deleteDepot, archiveDepot, unarchiveDepot,
} from '@/services/admin.service';
import type { Depot } from '@/services/admin.service';
import {
  Package, Eye, Trash2, FileText, CheckCircle,
  Archive, RotateCcw, Loader2,
} from "@/components/icons";
import { toast } from 'sonner';
import { apiMessage } from '@/lib/errors';
import {
  AdminPageHeader, AdminStatsCard, AdminEmptyState, AdminTabs, StatusBadge,
  ActionButton, SearchInput,
  AdminTable, AdminTableHeader, AdminTableBody, AdminTableRow,
  AdminTableHead, AdminTableCell,
} from '@/components/admin';
import { assetUrl } from '@/lib/assets';

function formatSize(bytes: number) {
  if (!bytes) return '—';
  const k = 1024;
  const s = ['B', 'KB', 'MB', 'GB'];
  const i = Math.floor(Math.log(bytes) / Math.log(k));
  return `${parseFloat((bytes / Math.pow(k, i)).toFixed(1))} ${s[i]}`;
}

type ConfirmType = 'delete' | 'archive' | 'unarchive';
interface ConfirmState { type: ConfirmType; depotId: string; title: string }

const STATUS_TABS = [
  { key: 'all',       label: 'Tous' },
  { key: 'PENDING',   label: 'En attente' },
  { key: 'PUBLISHED', label: 'Publiés' },
  { key: 'DRAFT',     label: 'Brouillons' },
  { key: 'REJECTED',  label: 'Rejetés' },
  { key: 'ARCHIVED',  label: 'Archivés' },
] as const;

export default function AdminDepots() {
  const [search, setSearch]         = useState('');
  const [statusTab, setStatusTab]   = useState<string>('all');
  const [confirmState, setConfirmState]   = useState<ConfirmState | null>(null);

  const qc = useQueryClient();
  const navigate = useNavigate();

  const { data: depots = [], isLoading } = useQuery<Depot[]>({
    queryKey: ['depots'], queryFn: getDepots,
  });

  const invalidate = () => qc.invalidateQueries({ queryKey: ['depots'] });

  const deleteMut    = useMutation({ mutationFn: deleteDepot,    onSuccess: () => { invalidate(); toast.success('Dépôt supprimé');    setConfirmState(null); }, onError: (error: unknown) => toast.error(apiMessage(error, "L'action a échoué.")) });
  const archiveMut   = useMutation({ mutationFn: archiveDepot,   onSuccess: () => { invalidate(); toast.success('Dépôt archivé');     setConfirmState(null); }, onError: (error: unknown) => toast.error(apiMessage(error, "L'action a échoué.")) });
  const unarchiveMut = useMutation({ mutationFn: unarchiveDepot, onSuccess: () => { invalidate(); toast.success('Dépôt désarchivé'); setConfirmState(null); }, onError: (error: unknown) => toast.error(apiMessage(error, "L'action a échoué.")) });

  const isPending = deleteMut.isPending || archiveMut.isPending || unarchiveMut.isPending;

  const handleConfirm = () => {
    if (!confirmState) return;
    const { type, depotId } = confirmState;
    if (type === 'delete')     deleteMut.mutate(depotId);
    if (type === 'archive')    archiveMut.mutate(depotId);
    if (type === 'unarchive')  unarchiveMut.mutate(depotId);
  };

  const filtered = depots.filter(d => {
    const matchStatus = statusTab === 'all' || d.status === statusTab;
    const matchSearch = !search || d.title.toLowerCase().includes(search.toLowerCase());
    return matchStatus && matchSearch;
  });

  const count = (s: string) => s === 'all' ? depots.length : depots.filter(d => d.status === s).length;

  return (
    <div>
      <AdminPageHeader
        title="Mémoires"
        description="Vérification, publication et archivage des dépôts"
        photo="library"
      />

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <AdminStatsCard title="Dépôts" value={depots.length} icon={<Package />} onClick={() => setStatusTab('all')} active={statusTab === 'all'} />
        <AdminStatsCard title="Publiés" value={count('PUBLISHED')} icon={<CheckCircle />} onClick={() => setStatusTab('PUBLISHED')} active={statusTab === 'PUBLISHED'} />
        <AdminStatsCard title="En vérification" value={count('PENDING')} icon={<FileText />} onClick={() => setStatusTab('PENDING')} active={statusTab === 'PENDING'} />
        <AdminStatsCard title="Documents" value={depots.reduce((t, d) => t + (d.documents?.length || 0), 0)} icon={<FileText />} />
      </div>

      <div className="mt-3 overflow-hidden rounded-2xl bg-card">
        <div className="flex flex-col gap-2 border-b border-border px-2 sm:px-4 lg:flex-row lg:items-center lg:justify-between">
          <AdminTabs id="depots" value={statusTab} onChange={setStatusTab} tabs={STATUS_TABS.map(t => ({ key: t.key, label: t.label, count: count(t.key) }))} />
          <div className="px-2 pb-3 lg:w-80 lg:p-0">
            <SearchInput value={search} onChange={setSearch} placeholder="Rechercher un dépôt" />
          </div>
        </div>

        {/* Table */}
        {isLoading ? (
          <TableSkeleton rows={6} columns={4} />
        ) : !filtered.length ? (
          <AdminEmptyState
            title="Aucun dépôt"
            description="Aucun dépôt ne correspond aux critères sélectionnés."
            icon={<Package className="h-6 w-6" />}
          />
        ) : (
          <AdminTable>
            <AdminTableHeader>
              <tr>
                <AdminTableHead>Dépôt</AdminTableHead>
                <AdminTableHead className="hidden md:table-cell">Catégorie</AdminTableHead>
                <AdminTableHead className="hidden sm:table-cell">Statut</AdminTableHead>
                <AdminTableHead className="hidden sm:table-cell">Docs</AdminTableHead>
                <AdminTableHead className="hidden lg:table-cell">Taille</AdminTableHead>
                <AdminTableHead className="hidden md:table-cell">Date</AdminTableHead>
                <AdminTableHead className="text-right">Actions</AdminTableHead>
              </tr>
            </AdminTableHeader>
            <AdminTableBody>
              {filtered.map(depot => (
                <AdminTableRow key={depot.depot_id}>
                  <AdminTableCell>
                    <div className="flex items-center gap-3">
                      {depot.preview_image ? (
                        <img src={assetUrl(depot.preview_image)} alt="" className="hidden h-10 w-14 shrink-0 rounded-lg object-cover sm:block" />
                      ) : (
                        <div className="hidden h-10 w-14 shrink-0 place-items-center rounded-lg bg-gold-soft sm:grid text-accent">
                          <Package className="size-4" />
                        </div>
                      )}
                      <div>
                        <Link to={`/admin/depots/${depot.depot_id}`} className="text-sm leading-tight font-medium text-foreground transition-colors hover:text-accent">{depot.title}</Link>
                        <span className="mt-1.5 inline-block sm:hidden"><StatusBadge status={depot.status} /></span>
                        {depot.description && (
                          <p className="max-sm:hidden text-xs text-muted-foreground line-clamp-1 max-w-[16rem]">{depot.description}</p>
                        )}
                      </div>
                    </div>
                  </AdminTableCell>
                  <AdminTableCell className="hidden md:table-cell">
                    <span className="text-xs text-muted-foreground">{depot.category?.name ?? '—'}</span>
                  </AdminTableCell>
                  <AdminTableCell className="hidden sm:table-cell"><StatusBadge status={depot.status} /></AdminTableCell>
                  <AdminTableCell className="hidden sm:table-cell">
                    <span className="flex items-center gap-1 text-xs text-muted-foreground">
                      <FileText className="h-3 w-3" /> {depot.documents?.length ?? 0}
                    </span>
                  </AdminTableCell>
                  <AdminTableCell className="hidden lg:table-cell">
                    <span className="text-xs whitespace-nowrap text-muted-foreground">{formatSize(depot.total_size ?? 0)}</span>
                  </AdminTableCell>
                  <AdminTableCell className="hidden md:table-cell">
                    <span className="text-xs text-muted-foreground">
                      {new Date(depot.created_at).toLocaleDateString('fr-FR')}
                    </span>
                  </AdminTableCell>
                  <AdminTableCell className="text-right">
                    <div className="flex items-center justify-end gap-1">
                      {depot.status === 'PUBLISHED' &&
                        <ActionButton icon={<Archive    className="h-3.5 w-3.5" />} title="Archiver"    onClick={() => setConfirmState({ type: 'archive',   depotId: depot.depot_id, title: depot.title })} variant="warning" />}
                      {depot.status === 'ARCHIVED' &&
                        <ActionButton icon={<RotateCcw  className="h-3.5 w-3.5" />} title="Désarchiver" onClick={() => setConfirmState({ type: 'unarchive', depotId: depot.depot_id, title: depot.title })} variant="info" />}
                      <ActionButton icon={<Eye     className="h-3.5 w-3.5" />} title="Examiner"   onClick={() => navigate(`/admin/depots/${depot.depot_id}`)} />
                      <ActionButton icon={<Trash2  className="h-3.5 w-3.5" />} title="Supprimer"  onClick={() => setConfirmState({ type: 'delete', depotId: depot.depot_id, title: depot.title })} variant="danger" />
                    </div>
                  </AdminTableCell>
                </AdminTableRow>
              ))}
            </AdminTableBody>
          </AdminTable>
        )}
      </div>

      {/* ── Confirm dialog (non-destructive) ── */}
      {confirmState && confirmState.type !== 'delete' && (
        <AlertDialog open onOpenChange={open => !open && setConfirmState(null)}>
          <AlertDialogContent>
            <AlertDialogHeader>
              <AlertDialogTitle>
                {{ archive: 'Archiver', unarchive: 'Désarchiver' }[confirmState.type]}
                {' «'}{confirmState.title}{'» ?'}
              </AlertDialogTitle>
              <AlertDialogDescription>
                {{ archive: 'Le dépôt ne sera plus visible publiquement.', unarchive: 'Le dépôt sera remis en statut publié.' }[confirmState.type]}
              </AlertDialogDescription>
            </AlertDialogHeader>
            <AlertDialogFooter>
              <AlertDialogCancel>Annuler</AlertDialogCancel>
              <AlertDialogAction onClick={handleConfirm} disabled={isPending}>
                {isPending ? <Loader2 className="h-4 w-4 animate-spin" /> : 'Confirmer'}
              </AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        </AlertDialog>
      )}

      {/* ── Delete confirm ── */}
      {confirmState?.type === 'delete' && (
        <AlertDialog open onOpenChange={open => !open && setConfirmState(null)}>
          <AlertDialogContent>
            <AlertDialogHeader>
              <AlertDialogTitle>Supprimer «{confirmState.title}» ?</AlertDialogTitle>
              <AlertDialogDescription>
                Cette action est irréversible. Le dépôt et tous ses documents seront définitivement supprimés.
              </AlertDialogDescription>
            </AlertDialogHeader>
            <AlertDialogFooter>
              <AlertDialogCancel>Annuler</AlertDialogCancel>
              <AlertDialogAction className="bg-destructive hover:bg-destructive/90" onClick={handleConfirm} disabled={isPending}>
                {isPending ? <Loader2 className="h-4 w-4 animate-spin" /> : 'Supprimer'}
              </AlertDialogAction>
            </AlertDialogFooter>
          </AlertDialogContent>
        </AlertDialog>
      )}
    </div>
  );
}
