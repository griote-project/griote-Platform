import { useState } from "react"
import { Link } from "react-router-dom"
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { toast } from "sonner"

import { StatusBadge } from "@/components/brand/StatusBadge"
import { EmptyState } from "@/components/content/EmptyState"
import { Plus } from "@/components/icons"
import { Stagger, StaggerItem } from "@/components/motion/primitives"
import { AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle } from "@/components/ui/alert-dialog"
import { Button } from "@/components/ui/button"
import { Switch } from "@/components/ui/switch"
import { apiMessage } from "@/lib/errors"
import { formatDate } from "@/lib/format"
import { depotPath } from "@/lib/share"
import type { Depot } from "@/services/admin.service"
import { deleteDepot, getMyDepots, setDepotDownloadable } from "@/services/depot.service"

export function MyMemoires() {
  const client = useQueryClient()
  const [toDelete, setToDelete] = useState<Depot | null>(null)
  const { data: depots = [], isLoading } = useQuery({ queryKey: ["my-depots"], queryFn: getMyDepots })
  const refresh = () => client.invalidateQueries({ queryKey: ["my-depots"] })

  const remove = useMutation({
    mutationFn: (id: string) => deleteDepot(id),
    onSuccess: () => {
      setToDelete(null)
      refresh()
    },
  })

  const allow = useMutation({
    mutationFn: ({ id, downloadable }: { id: string; downloadable: boolean }) => setDepotDownloadable(id, downloadable),
    onSuccess: (_, { downloadable }) => {
      toast.success(downloadable ? "Le téléchargement est autorisé." : "Le téléchargement est désactivé.")
      void client.invalidateQueries({ queryKey: ["depot"] })
      return refresh()
    },
    onError: (error) => toast.error(apiMessage(error, "Votre choix n'a pas été enregistré. Réessayez.")),
  })

  return (
    <div className="flex flex-col gap-6">
      <div className="flex items-center justify-between gap-4">
        <h2 className="text-2xl">Mes mémoires</h2>
        <Button asChild>
          <Link to="/mon-compte/depot-creation">
            <Plus /> Déposer
          </Link>
        </Button>
      </div>

      {isLoading && <div className="h-32 animate-pulse rounded-2xl bg-secondary/60" />}

      {!isLoading && depots.length === 0 && (
        <EmptyState
          title="Vous n'avez rien déposé pour l'instant"
          text="Déposez votre mémoire de master : nous le vérifions et le validons."
          action={
            <Button asChild>
              <Link to="/mon-compte/depot-creation">Déposer mon premier mémoire</Link>
            </Button>
          }
        />
      )}

      <Stagger className="flex flex-col gap-3">
        {depots.map((depot) => {
          const editable = ["DRAFT", "CHANGES_REQUESTED", "REJECTED"].includes(depot.status)
          return (
            <StaggerItem key={depot.depot_id} className="rounded-2xl border border-border bg-card p-5">
              <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                  <Link to={depotPath(depot)} className="text-lg leading-snug font-semibold transition-colors hover:text-primary">
                    {depot.title}
                  </Link>
                  <p className="mt-1 text-sm text-muted-foreground">Modifié le {formatDate(depot.updated_at)}</p>
                </div>
                <StatusBadge status={depot.status} />
              </div>

              {depot.rejection_reason && (depot.status === "REJECTED" || depot.status === "CHANGES_REQUESTED") && (
                <p className="mt-4 rounded-lg bg-gold-soft p-3 text-sm text-ink">
                  <span className="font-semibold">Message de l'équipe : </span>
                  {depot.rejection_reason}
                </p>
              )}

              <label className="mt-4 flex cursor-pointer items-center justify-between gap-4 rounded-xl bg-secondary/60 p-4">
                <span className="min-w-0">
                  <span className="block font-medium">Autoriser le téléchargement</span>
                  <span className="block text-sm text-muted-foreground">
                    {depot.downloadable === false
                      ? "Les membres lisent en ligne, avec leur nom sur chaque page, ou vous écrivent."
                      : "Les membres peuvent enregistrer le fichier."}
                  </span>
                </span>
                <Switch
                  checked={depot.downloadable !== false}
                  disabled={allow.isPending}
                  onCheckedChange={(downloadable) => allow.mutate({ id: depot.depot_id, downloadable })}
                />
              </label>

              <div className="mt-4 flex flex-wrap gap-2">
                {editable && (
                  <>
                    <Button asChild size="sm" variant="outline">
                      <Link to={`/mon-compte/depot-creation?id=${depot.depot_id}`}>Compléter</Link>
                    </Button>
                    <Button asChild size="sm">
                      <Link to={`/mon-compte/depot-creation?id=${depot.depot_id}&etape=envoi`}>Envoyer pour vérification</Link>
                    </Button>
                  </>
                )}
                {depot.status === "PUBLISHED" && (
                  <Button asChild size="sm" variant="outline">
                    <Link to={`/mon-compte/depot-creation?id=${depot.depot_id}`}>Modifier</Link>
                  </Button>
                )}
                {depot.status !== "PUBLISHED" && (
                  <Button size="sm" variant="ghost" className="text-destructive hover:text-destructive" onClick={() => setToDelete(depot)}>
                    Supprimer
                  </Button>
                )}
              </div>
              {depot.status === "PUBLISHED" && <p className="mt-3 text-xs text-muted-foreground">Le modifier le retire du site : renvoyez-le ensuite pour qu'il soit vérifié et remis en ligne.</p>}
            </StaggerItem>
          )
        })}
      </Stagger>

      <AlertDialog open={!!toDelete} onOpenChange={(open) => !open && setToDelete(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Supprimer ce mémoire ?</AlertDialogTitle>
            <AlertDialogDescription>« {toDelete?.title} » et ses fichiers seront effacés. Cette action est définitive.</AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Annuler</AlertDialogCancel>
            <AlertDialogAction onClick={() => toDelete && remove.mutate(toDelete.depot_id)}>Supprimer</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}
