import { useState, useMemo } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { Tag as TagIcon, Plus, Edit2, Trash2, Check } from "@/components/icons";
import { getTags, createTag, updateTag, deleteTag } from '../../../services/tag.service';
import type { Tag } from '../../../types/tag';
import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription,
} from '../../../components/ui/dialog';
import {
  AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent,
  AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import TagForm from './TagForm';
import { AdminPageHeader, AdminEmptyState, GoldButton, SearchInput } from '@/components/admin';

function TagChip({
  tag, onEdit, onDelete, onValidate,
}: { tag: Tag; onEdit: () => void; onDelete: () => void; onValidate: () => void }) {
  return (
    <div className="flex items-center gap-1 rounded-full bg-secondary py-1 pr-1 pl-4 text-sm font-medium transition-colors hover:bg-gold-soft">
      <span>{tag.name}</span>
      {tag.proposed && <span className="rounded-full bg-warning/15 px-2 py-0.5 text-xs font-semibold text-warning">Proposé</span>}
      {tag.proposed && (
        <button onClick={onValidate} title="Valider tel quel" aria-label={`Valider ${tag.name}`} className="grid size-8 place-items-center rounded-full text-muted-foreground transition-colors hover:bg-white hover:text-success">
          <Check className="size-3.5" />
        </button>
      )}
      <button onClick={onEdit} title="Modifier" aria-label={`Modifier ${tag.name}`} className="grid size-8 place-items-center rounded-full text-muted-foreground transition-colors hover:bg-white hover:text-ink">
        <Edit2 className="size-3.5" />
      </button>
      <button onClick={onDelete} title="Supprimer" aria-label={`Supprimer ${tag.name}`} className="grid size-8 place-items-center rounded-full text-muted-foreground transition-colors hover:bg-white hover:text-destructive">
        <Trash2 className="size-3.5" />
      </button>
    </div>
  );
}

export default function AdminTags() {
  const [selected, setSelected]         = useState<Tag | null>(null);
  const [isCreateOpen, setCreateOpen]   = useState(false);
  const [isEditOpen, setEditOpen]       = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<Tag | null>(null);
  const [search, setSearch]             = useState('');

  const qc = useQueryClient();

  const { data: tags = [], isLoading } = useQuery<Tag[]>({
    queryKey: ['tags'],
    queryFn: getTags,
  });

  const createMut = useMutation({
    mutationFn: (data: { name: string }) => createTag(data.name),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['tags'] }); toast.success('Mot-clé créé'); setCreateOpen(false); },
    onError: () => toast.error('Erreur lors de la création'),
  });

  const updateMut = useMutation({
    mutationFn: (p: { id: number; data: { name: string } }) => updateTag(p.id, p.data),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['tags'] }); toast.success('Mot-clé mis à jour'); setEditOpen(false); setSelected(null); },
    onError: () => toast.error('Erreur lors de la mise à jour'),
  });

  const deleteMut = useMutation({
    mutationFn: (id: number) => deleteTag(id),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['tags'] }); toast.success('Mot-clé supprimé'); setDeleteTarget(null); },
    onError: () => toast.error('Erreur lors de la suppression'),
  });

  const filtered = useMemo(() =>
    tags.filter(t => t.name.toLowerCase().includes(search.toLowerCase())),
    [tags, search],
  );

  return (
    <div>
      <AdminPageHeader
        title="Mots-clés"
        description="Des mots libres pour retrouver mémoires et articles"
        photo="discussion"
        action={
          <GoldButton icon={<Plus />} onClick={() => setCreateOpen(true)}>
            Nouveau mot-clé
          </GoldButton>
        }
      />

      <div className="mb-3 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <SearchInput value={search} onChange={setSearch} placeholder="Filtrer les mots-clés" className="sm:w-96" />
        <span className="px-2 text-sm text-muted-foreground">
          {filtered.length} sur {tags.length} mot{tags.length !== 1 ? 's' : ''}-clé{tags.length !== 1 ? 's' : ''}
        </span>
      </div>

      {isLoading ? (
        <div className="flex flex-wrap gap-2 rounded-2xl bg-card p-5">
          {Array.from({ length: 12 }).map((_, i) => (
            <div key={i} className="h-10 animate-pulse rounded-full bg-secondary" style={{ width: `${90 + (i * 17) % 70}px` }} />
          ))}
        </div>
      ) : !filtered.length ? (
        <div className="rounded-2xl bg-card">
          <AdminEmptyState
            title={search ? 'Aucun mot-clé trouvé' : 'Aucun mot-clé'}
            description={search ? 'Essayez un autre terme.' : 'Créez un premier mot-clé pour étiqueter les contenus.'}
            icon={<TagIcon />}
            action={!search ? (
              <GoldButton icon={<Plus />} onClick={() => setCreateOpen(true)}>
                Créer un mot-clé
              </GoldButton>
            ) : undefined}
          />
        </div>
      ) : (
        <div className="flex flex-wrap gap-2 rounded-2xl bg-card p-5 sm:p-6">
          {filtered.map(tag => (
            <TagChip
              key={tag.tag_id}
              tag={tag}
              onEdit={() => { setSelected(tag); setEditOpen(true); }}
              onDelete={() => setDeleteTarget(tag)}
              onValidate={() => updateMut.mutate({ id: tag.tag_id, data: { name: tag.name } })}
            />
          ))}
        </div>
      )}

      {/* Create */}
      <Dialog open={isCreateOpen} onOpenChange={setCreateOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Créer un mot-clé</DialogTitle>
            <DialogDescription>Choisissez un nom court et descriptif.</DialogDescription>
          </DialogHeader>
          <TagForm loading={createMut.isPending} onSubmit={data => createMut.mutate(data)} />
        </DialogContent>
      </Dialog>

      {/* Edit */}
      <Dialog open={isEditOpen} onOpenChange={setEditOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Modifier le mot-clé</DialogTitle>
            <DialogDescription>Renommez «{selected?.name}».</DialogDescription>
          </DialogHeader>
          {selected && (
            <TagForm
              initialValues={{ name: selected.name }}
              loading={updateMut.isPending}
              onSubmit={data => updateMut.mutate({ id: selected.tag_id, data })}
            />
          )}
        </DialogContent>
      </Dialog>

      {/* Delete confirm */}
      <AlertDialog open={!!deleteTarget} onOpenChange={open => !open && setDeleteTarget(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Supprimer le mot-clé «{deleteTarget?.name}» ?</AlertDialogTitle>
            <AlertDialogDescription>
              Ce mot-clé sera retiré de tous les contenus auxquels il est associé.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Annuler</AlertDialogCancel>
            <AlertDialogAction
              className="bg-destructive hover:bg-destructive/90"
              onClick={() => deleteTarget && deleteMut.mutate(deleteTarget.tag_id)}
            >
              Supprimer
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}
