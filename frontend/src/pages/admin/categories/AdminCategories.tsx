import { useState, useMemo } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import { FolderOpen, Plus, Edit2, Trash2, Hash, Check } from "@/components/icons";
import { getCategories, createCategory, updateCategory, deleteCategory } from '../../../services/category.service';
import type { Category } from '../../../types/category';
import {
  Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription,
} from '../../../components/ui/dialog';
import {
  AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent,
  AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import CategoryForm from './CategoryForm';
import {
  AdminPageHeader, AdminEmptyState, GoldButton, SearchInput,
  ActionButton, AdminTable, AdminTableHeader, AdminTableBody,
  AdminTableRow, AdminTableHead, AdminTableCell,
} from '@/components/admin';

export default function AdminCategories() {
  const [selected, setSelected]       = useState<Category | null>(null);
  const [isCreateOpen, setCreateOpen] = useState(false);
  const [isEditOpen, setEditOpen]     = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<Category | null>(null);
  const [search, setSearch]           = useState('');

  const qc = useQueryClient();

  const { data: categories = [], isLoading } = useQuery<Category[]>({
    queryKey: ['categories'],
    queryFn: getCategories,
  });

  const createMut = useMutation({
    mutationFn: (name: string) => createCategory(name),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['categories'] }); toast.success('Catégorie créée'); setCreateOpen(false); },
    onError: () => toast.error('Erreur lors de la création'),
  });

  const updateMut = useMutation({
    mutationFn: (payload: { id: number; name: string }) => updateCategory(payload.id, payload.name),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['categories'] }); toast.success('Catégorie mise à jour'); setEditOpen(false); setSelected(null); },
    onError: () => toast.error('Erreur lors de la mise à jour'),
  });

  const deleteMut = useMutation({
    mutationFn: (id: number) => deleteCategory(id),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['categories'] }); toast.success('Catégorie supprimée'); setDeleteTarget(null); },
    onError: () => toast.error('Erreur lors de la suppression'),
  });

  const filtered = useMemo(() =>
    categories.filter(c => c.name.toLowerCase().includes(search.toLowerCase())),
    [categories, search],
  );

  return (
    <div>
      <AdminPageHeader
        title="Domaines"
        description="Les thèmes qui classent mémoires et articles"
        photo="campus"
        action={
          <GoldButton icon={<Plus />} onClick={() => setCreateOpen(true)}>
            Nouveau domaine
          </GoldButton>
        }
      />

      <div className="mb-3 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <SearchInput value={search} onChange={setSearch} placeholder="Rechercher un domaine" className="sm:w-96" />
        <span className="px-2 text-sm text-muted-foreground">
          {filtered.length} sur {categories.length} domaine{categories.length !== 1 ? 's' : ''}
        </span>
      </div>

      {/* Table */}
      {isLoading ? (
        <div className="space-y-2">
          {Array.from({ length: 5 }).map((_, i) => (
            <div key={i} className="h-14 animate-pulse rounded-2xl bg-card" />
          ))}
        </div>
      ) : !filtered.length ? (
        <AdminEmptyState
          title="Aucun domaine"
          description="Créez un premier domaine pour classer les contenus."
          icon={<FolderOpen className="h-6 w-6" />}
          action={
            <GoldButton icon={<Plus />} onClick={() => setCreateOpen(true)}>
              Créer un domaine
            </GoldButton>
          }
        />
      ) : (
        <AdminTable>
          <AdminTableHeader>
            <tr>
              <AdminTableHead>Nom</AdminTableHead>
              <AdminTableHead className="hidden sm:table-cell">Créée le</AdminTableHead>
              <AdminTableHead className="text-right">Actions</AdminTableHead>
            </tr>
          </AdminTableHeader>
          <AdminTableBody>
            {filtered.map(cat => (
              <AdminTableRow key={cat.category_id}>
                <AdminTableCell>
                  <div className="flex items-center gap-3">
                    <span className="grid size-9 place-items-center rounded-full bg-gold-soft text-accent"><Hash className="size-4" /></span>
                    <span className="font-medium text-foreground">
                      {cat.name}
                      {cat.proposed && <span className="ml-2 rounded-full bg-warning/15 px-2 py-0.5 align-middle text-xs font-semibold text-warning">Proposé</span>}
                    </span>
                  </div>
                </AdminTableCell>
                <AdminTableCell className="hidden sm:table-cell">
                  <span className="text-xs text-muted-foreground">
                    {cat.created_at ? new Date(cat.created_at).toLocaleDateString('fr-FR') : '—'}
                  </span>
                </AdminTableCell>
                <AdminTableCell className="text-right">
                  <div className="flex items-center justify-end gap-1.5">
                    {cat.proposed && (
                      <ActionButton
                        icon={<Check />}
                        title="Valider tel quel"
                        onClick={() => updateMut.mutate({ id: cat.category_id, name: cat.name })}
                      />
                    )}
                    <ActionButton
                      icon={<Edit2 className="h-3.5 w-3.5" />}
                      title="Modifier"
                      onClick={() => { setSelected(cat); setEditOpen(true); }}
                    />
                    <ActionButton
                      icon={<Trash2 className="h-3.5 w-3.5" />}
                      title="Supprimer"
                      onClick={() => setDeleteTarget(cat)}
                      variant="danger"
                    />
                  </div>
                </AdminTableCell>
              </AdminTableRow>
            ))}
          </AdminTableBody>
        </AdminTable>
      )}

      {/* Create */}
      <Dialog open={isCreateOpen} onOpenChange={setCreateOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Créer un domaine</DialogTitle>
            <DialogDescription>Donnez un nom unique à cette catégorie.</DialogDescription>
          </DialogHeader>
          <CategoryForm loading={createMut.isPending} onSubmit={name => createMut.mutate(name)} />
        </DialogContent>
      </Dialog>

      {/* Edit */}
      <Dialog open={isEditOpen} onOpenChange={setEditOpen}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Modifier la catégorie</DialogTitle>
            <DialogDescription>Renommez «{selected?.name}».</DialogDescription>
          </DialogHeader>
          {selected && (
            <CategoryForm
              initialName={selected.name}
              loading={updateMut.isPending}
              onSubmit={name => updateMut.mutate({ id: selected.category_id, name })}
            />
          )}
        </DialogContent>
      </Dialog>

      {/* Delete confirm */}
      <AlertDialog open={!!deleteTarget} onOpenChange={open => !open && setDeleteTarget(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Supprimer «{deleteTarget?.name}» ?</AlertDialogTitle>
            <AlertDialogDescription>
              Ce domaine sera supprimé définitivement. Les contenus associés ne seront pas supprimés.
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Annuler</AlertDialogCancel>
            <AlertDialogAction
              className="bg-destructive hover:bg-destructive/90"
              onClick={() => deleteTarget && deleteMut.mutate(deleteTarget.category_id)}
            >
              Supprimer
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
}
