import { useRef, useState, type DragEvent, type FormEvent } from "react"
import { useMutation } from "@tanstack/react-query"
import { toast } from "sonner"

import { ActionButton, AdminEmptyState, AdminPageHeader, GoldButton, SearchInput } from "@/components/admin/AdminComponents"
import { Copy, Edit, ImageIcon, Loader2, Trash2, Upload } from "@/components/icons"
import {
  AlertDialog, AlertDialogAction, AlertDialogCancel, AlertDialogContent,
  AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle,
} from "@/components/ui/alert-dialog"
import { Button } from "@/components/ui/button"
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog"
import { Input } from "@/components/ui/input"
import { ACCEPTED_IMAGES, useLibraryImages, useRefreshLibrary, useUploadImages } from "@/hooks/useLibrary"
import { usePageMeta } from "@/hooks/usePageMeta"
import { assetUrl } from "@/lib/assets"
import { apiMessage } from "@/lib/errors"
import { formatSize } from "@/lib/format"
import { cn } from "@/lib/utils"
import { deleteLibraryImage, renameLibraryImage, type LibraryImage } from "@/services/site.service"
import { Skeleton } from "@/components/ui/skeleton"

/** The pictures the team keeps to use again, on the site or as covers. */
export default function AdminGallery() {
  usePageMeta("Galerie — Administration Griote Project", "Les images de l'équipe.")
  const [search, setSearch] = useState("")
  const [over, setOver] = useState(false)
  const [renaming, setRenaming] = useState<LibraryImage | null>(null)
  const [name, setName] = useState("")
  const [deleting, setDeleting] = useState<LibraryImage | null>(null)
  const input = useRef<HTMLInputElement>(null)
  const library = useLibraryImages(search)
  const upload = useUploadImages()
  const refresh = useRefreshLibrary()

  const importFiles = (files: FileList | null) => {
    const images = Array.from(files ?? []).filter((file) => file.type.startsWith("image/"))
    if (images.length) upload.mutate(images, { onSuccess: (kept) => toast.success(kept.length > 1 ? `${kept.length} images importées.` : "Image importée.") })
    if (input.current) input.current.value = ""
  }

  const drop = (event: DragEvent) => {
    event.preventDefault()
    setOver(false)
    importFiles(event.dataTransfer.files)
  }

  const rename = useMutation({
    mutationFn: ({ id, next }: { id: number; next: string }) => renameLibraryImage(id, next),
    onSuccess: () => { setRenaming(null); refresh() },
    onError: (error) => toast.error(apiMessage(error, "L'image n'a pas pu être renommée.")),
  })

  const remove = useMutation({
    mutationFn: deleteLibraryImage,
    onSuccess: () => { toast.success("Image supprimée."); refresh() },
    onError: (error) => toast.error(apiMessage(error, "L'image n'a pas pu être supprimée.")),
  })

  const copy = async (image: LibraryImage) => {
    await navigator.clipboard.writeText(assetUrl(image.url)!.replace(/^\//, `${window.location.origin}/`))
    toast.success("Adresse de l'image copiée.")
  }

  const submitName = (event: FormEvent) => {
    event.preventDefault()
    if (renaming && name.trim()) rename.mutate({ id: renaming.image_id, next: name.trim() })
  }

  const importButton = (
    <GoldButton disabled={upload.isPending} onClick={() => input.current?.click()} icon={upload.isPending ? <Loader2 /> : <Upload />}>
      {upload.isPending ? "Import en cours…" : "Importer des images"}
    </GoldButton>
  )

  return (
    <div
      onDragOver={(event) => { event.preventDefault(); setOver(true) }}
      onDragLeave={(event) => { if (!event.currentTarget.contains(event.relatedTarget as Node)) setOver(false) }}
      onDrop={drop}
    >
      <AdminPageHeader title="Galerie" description="Les images à réutiliser sur le site, les articles et les annonces." photo="writing" action={importButton} />
      <input ref={input} type="file" accept={ACCEPTED_IMAGES} multiple hidden onChange={(event) => importFiles(event.target.files)} />

      <div className="mb-3 flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
        <SearchInput value={search} onChange={setSearch} placeholder="Rechercher une image" className="sm:w-80 [&_input]:bg-card" />
        <p className="text-sm text-muted-foreground tabular-nums">{library.total} image{library.total > 1 ? "s" : ""}</p>
      </div>

      <div className={cn("min-h-[20rem] rounded-2xl border-2 border-dashed p-1 transition-colors", over ? "border-accent bg-gold-soft" : "border-transparent")}>
        {library.isError && (
          <p role="alert" className="rounded-2xl bg-card p-4 text-sm text-destructive">
            La galerie n'a pas pu être chargée. <button type="button" onClick={() => library.refetch()} className="font-semibold underline">Réessayer</button>
          </p>
        )}
        {library.isLoading && (
          <div role="status" aria-label="Chargement de la galerie" className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5">
            {Array.from({ length: 10 }, (_, index) => (
              <div key={index} className="overflow-hidden rounded-2xl bg-card">
                <Skeleton className="aspect-[4/3] rounded-none bg-secondary" />
                <div className="flex flex-col gap-2 p-3">
                  <Skeleton className="h-4 w-3/4" />
                  <Skeleton className="h-3 w-1/3" />
                </div>
              </div>
            ))}
          </div>
        )}
        {!library.isLoading && !library.isError && library.images.length === 0 && (
          <div className="rounded-2xl bg-card">
            <AdminEmptyState
              icon={<ImageIcon />}
              title={search ? "Aucune image à ce nom" : "La galerie est vide"}
              description={search ? undefined : "Importez des images depuis votre ordinateur, ou glissez-les ici."}
              action={search ? undefined : importButton}
            />
          </div>
        )}
        <ul className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4 2xl:grid-cols-6">
          {library.images.map((image) => (
            <li key={image.image_id} className="overflow-hidden rounded-2xl bg-card">
              <a href={assetUrl(image.url)} target="_blank" rel="noreferrer" className="block aspect-[4/3] overflow-hidden bg-secondary">
                <img src={assetUrl(image.url)} alt={image.name} loading="lazy" className="size-full object-cover transition-transform duration-500 ease-out-expo hover:scale-[1.04]" />
              </a>
              <div className="px-3 pt-2 pb-1">
                <p className="truncate text-sm font-medium" title={image.name}>{image.name}</p>
                <p className="text-xs text-muted-foreground">{formatSize(image.size_bytes)}</p>
                <div className="-mx-1.5 flex justify-end">
                  <ActionButton icon={<Copy />} title="Copier l'adresse" onClick={() => copy(image)} />
                  <ActionButton icon={<Edit />} title="Renommer" onClick={() => { setRenaming(image); setName(image.name) }} />
                  <ActionButton icon={<Trash2 />} title="Supprimer" variant="danger" onClick={() => setDeleting(image)} />
                </div>
              </div>
            </li>
          ))}
        </ul>
        {library.hasNextPage && (
          <Button variant="outline" className="mt-3 w-full rounded-full bg-card" disabled={library.isFetchingNextPage} onClick={() => library.fetchNextPage()}>Voir plus</Button>
        )}
      </div>

      <Dialog open={!!renaming} onOpenChange={(open) => !open && setRenaming(null)}>
        <DialogContent className="rounded-2xl">
          <DialogHeader>
            <DialogTitle>Renommer l'image</DialogTitle>
            <DialogDescription>Le nom sert à la retrouver dans la galerie.</DialogDescription>
          </DialogHeader>
          <form onSubmit={submitName} className="flex flex-col gap-3">
            <Input value={name} onChange={(event) => setName(event.target.value)} aria-label="Nom de l'image" maxLength={255} autoFocus />
            <Button type="submit" variant="accent" className="rounded-full" disabled={!name.trim() || rename.isPending}>Enregistrer</Button>
          </form>
        </DialogContent>
      </Dialog>

      <AlertDialog open={!!deleting} onOpenChange={(open) => !open && setDeleting(null)}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Supprimer « {deleting?.name} » ?</AlertDialogTitle>
            <AlertDialogDescription>L'image quitte la galerie définitivement. Les couvertures déjà publiées gardent leur copie.</AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Annuler</AlertDialogCancel>
            <AlertDialogAction onClick={() => deleting && remove.mutate(deleting.image_id)}>Supprimer</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  )
}
