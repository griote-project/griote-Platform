import { useMemo, useState } from "react"
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { toast } from "sonner"

import {
  ActionButton, AdminEmptyState, AdminPageHeader, AdminTable, AdminTableBody, AdminTableCell, AdminTableHead,
  AdminTableHeader, AdminTableRow, GoldButton, SearchInput,
} from "@/components/admin"
import { Bank, Check, Edit2, Plus, Trash2 } from "@/components/icons"
import {
  AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogFooter,
  AlertDialogHeader, AlertDialogTitle,
} from "@/components/ui/alert-dialog"
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog"
import { apiMessage } from "@/lib/errors"
import {
  createInstitution, deleteInstitution, getInstitutions, updateInstitution, type InstitutionData,
} from "@/services/institution.service"
import type { Institution } from "@/types/institution"

import InstitutionForm from "./InstitutionForm"

export default function AdminInstitutions() {
  const [selected, setSelected] = useState<Institution | null>(null)
  const [creating, setCreating] = useState(false)
  const [deleteTarget, setDeleteTarget] = useState<Institution | null>(null)
  const [search, setSearch] = useState("")
  const qc = useQueryClient()

  const { data: institutions = [], isLoading } = useQuery<Institution[]>({ queryKey: ["institutions"], queryFn: getInstitutions })
  const refresh = () => qc.invalidateQueries({ queryKey: ["institutions"] })

  const createMut = useMutation({
    mutationFn: (data: InstitutionData) => createInstitution(data),
    onSuccess: () => { refresh(); toast.success("Établissement créé"); setCreating(false) },
    onError: (err) => toast.error(apiMessage(err, "Erreur lors de la création")),
  })

  const updateMut = useMutation({
    mutationFn: (payload: { id: number; data: InstitutionData }) => updateInstitution(payload.id, payload.data),
    onSuccess: () => { refresh(); toast.success("Établissement mis à jour"); setSelected(null) },
    onError: (err) => toast.error(apiMessage(err, "Erreur lors de la mise à jour")),
  })

  const deleteMut = useMutation({
    mutationFn: (id: number) => deleteInstitution(id),
    onSuccess: () => { refresh(); toast.success("Établissement supprimé"); setDeleteTarget(null) },
    onError: (err) => toast.error(apiMessage(err, "Erreur lors de la suppression")),
  })

  const normalised = (text: string) => text.normalize("NFD").replace(/\p{Diacritic}/gu, "").toLowerCase()
  const filtered = useMemo(
    () => institutions.filter((item) => normalised(`${item.name} ${item.acronym ?? ""}`).includes(normalised(search))),
    [institutions, search],
  )
  const proposed = institutions.filter((item) => item.proposed).length

  return (
    <div>
      <AdminPageHeader
        title="Établissements"
        description="Les universités et écoles où les mémoires sont soutenus. Les membres peuvent ajouter la leur : relisez-les ici."
        photo="campus"
        action={<GoldButton icon={<Plus />} onClick={() => setCreating(true)}>Nouvel établissement</GoldButton>}
      />

      <div className="mb-3 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <SearchInput value={search} onChange={setSearch} placeholder="Rechercher un établissement" className="sm:w-96" />
        <span className="px-2 text-sm text-muted-foreground">
          {filtered.length} sur {institutions.length}
          {proposed > 0 && <> · <strong className="text-foreground">{proposed} à relire</strong></>}
        </span>
      </div>

      {isLoading ? (
        <div className="space-y-2">{Array.from({ length: 5 }).map((_, i) => <div key={i} className="h-14 animate-pulse rounded-2xl bg-card" />)}</div>
      ) : !filtered.length ? (
        <AdminEmptyState
          title={search ? "Aucun établissement trouvé" : "Aucun établissement"}
          description={search ? "Essayez un autre terme." : "Ajoutez un premier établissement."}
          icon={<Bank className="h-6 w-6" />}
          action={!search ? <GoldButton icon={<Plus />} onClick={() => setCreating(true)}>Créer un établissement</GoldButton> : undefined}
        />
      ) : (
        <AdminTable>
          <AdminTableHeader>
            <tr>
              <AdminTableHead>Nom</AdminTableHead>
              <AdminTableHead className="hidden sm:table-cell">Statut</AdminTableHead>
              <AdminTableHead className="text-right">Actions</AdminTableHead>
            </tr>
          </AdminTableHeader>
          <AdminTableBody>
            {filtered.map((item) => (
              <AdminTableRow key={item.institution_id}>
                <AdminTableCell>
                  <div className="flex items-center gap-3">
                    <span className="grid size-9 shrink-0 place-items-center rounded-full bg-gold-soft text-accent"><Bank className="size-4" /></span>
                    <span className="min-w-0">
                      <span className="block font-medium text-foreground">
                        {item.name}
                        {item.proposed && <span className="ml-2 rounded-full bg-warning/15 px-2 py-0.5 align-middle text-xs font-semibold text-warning">Proposé</span>}
                      </span>
                      {item.acronym && <span className="block text-xs text-muted-foreground">{item.acronym}</span>}
                    </span>
                  </div>
                </AdminTableCell>
                <AdminTableCell className="hidden sm:table-cell">
                  <span className="text-xs text-muted-foreground">{item.type === "PUBLIC" ? "Public" : "Privé"}</span>
                </AdminTableCell>
                <AdminTableCell className="text-right">
                  <div className="flex items-center justify-end gap-1.5">
                    {item.proposed && (
                      <ActionButton
                        icon={<Check />}
                        title="Valider tel quel"
                        onClick={() => updateMut.mutate({ id: item.institution_id, data: { name: item.name } })}
                      />
                    )}
                    <ActionButton icon={<Edit2 className="h-3.5 w-3.5" />} title="Modifier" onClick={() => setSelected(item)} />
                    <ActionButton icon={<Trash2 className="h-3.5 w-3.5" />} title="Supprimer" onClick={() => setDeleteTarget(item)} variant="danger" />
                  </div>
                </AdminTableCell>
              </AdminTableRow>
            ))}
          </AdminTableBody>
        </AdminTable>
      )}

      <Dialog open={creating} onOpenChange={setCreating}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Créer un établissement</DialogTitle>
            <DialogDescription>Le nom complet, tel qu'il doit s'écrire partout.</DialogDescription>
          </DialogHeader>
          <InstitutionForm loading={createMut.isPending} onSubmit={(data) => createMut.mutate(data)} />
        </DialogContent>
      </Dialog>

      <Dialog open={!!selected} onOpenChange={(open) => !open && setSelected(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Modifier l'établissement</DialogTitle>
            <DialogDescription>Corrigez l'écriture de « {selected?.name} ». Les mémoires déjà déposés gardent le nom sous lequel ils l'ont été.</DialogDescription>
          </DialogHeader>
          {selected && (
            <InstitutionForm
              initialValues={{ name: selected.name, acronym: selected.acronym, type: selected.type }}
              loading={updateMut.isPending}
              onSubmit={(data) => updateMut.mutate({ id: selected.institution_id, data })}
            />
          )}
        </DialogContent>
      </Dialog>

      <AlertDialog open={!!deleteTarget} onOpenChange={(open) => !open && setDeleteTarget(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Supprimer « {deleteTarget?.name} » ?</AlertDialogTitle>
            <AlertDialogDescription>Il disparaît de la liste proposée aux membres. Les mémoires déjà déposés gardent son nom.</AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Annuler</AlertDialogCancel>
            <AlertDialogAction className="bg-destructive hover:bg-destructive/90" onClick={() => deleteTarget && deleteMut.mutate(deleteTarget.institution_id)}>
              Supprimer
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}
