import { useCallback, useState } from "react"
import { Link, Navigate, useLocation, useParams } from "react-router-dom"
import { useQuery } from "@tanstack/react-query"

import { useAuth } from "@/auth/useAuth"
import { ArrowLeft, Download, Mail } from "@/components/icons"
import { PdfReader } from "@/components/reader/PdfReader"
import { ProtectedReader } from "@/components/reader/ProtectedReader"
import { Button } from "@/components/ui/button"
import { useDepot } from "@/hooks/useDepot"
import { useDocumentDownload } from "@/hooks/useDocumentDownload"
import { usePageMeta } from "@/hooks/usePageMeta"
import { canRead, splitDocuments } from "@/lib/documents"
import { depotPath } from "@/lib/share"
import { fetchDepotDocument } from "@/services/depot.service"

/** The work itself, full screen, read without leaving the site. */
export default function DepotReader() {
  const { id = "", documentId } = useParams()
  const { isAuthenticated, isLoading: checking } = useAuth()
  const location = useLocation()
  const [broken, setBroken] = useState(false)
  const markBroken = useCallback(() => setBroken(true), [])

  const { depot, savable, isError } = useDepot(id, isAuthenticated)
  const depotId = String(depot?.depot_id ?? "")
  const { download, busy } = useDocumentDownload(depotId)
  const { main, annexes } = splitDocuments(depot?.documents)
  const doc = documentId ? [main, ...annexes].find((item) => String(item?.document_id) === documentId) : main
  const readable = !!doc && canRead(doc)
  const file = useQuery({
    queryKey: ["depot-file", depotId, doc?.document_id],
    queryFn: () => fetchDepotDocument(depotId, doc!.document_id),
    enabled: isAuthenticated && readable && savable,
    staleTime: Infinity,
    retry: 1,
  })
  usePageMeta(depot ? `${depot.title} — Lecture` : "Lecture — Griote Project")

  if (checking) return null
  if (!isAuthenticated) return <Navigate to="/connexion" replace state={{ from: location }} />

  const failed = broken || isError || file.isError || (!!depot && !readable)
  return (
    <div className="flex h-dvh flex-col bg-background">
      <header className="flex items-center gap-2 border-b border-border px-2 py-2 pt-[max(0.5rem,env(safe-area-inset-top))] sm:px-4">
        <Button asChild variant="ghost" size="icon" className="shrink-0 rounded-full">
          <Link to={depot ? depotPath(depot) : `/depots/${id}`} aria-label="Revenir à la présentation"><ArrowLeft /></Link>
        </Button>
        <div className="min-w-0 flex-1">
          <h1 className="truncate text-base leading-tight font-semibold tracking-normal">{depot?.title ?? "Lecture"}</h1>
          {documentId && doc && <p className="truncate text-xs text-muted-foreground">{doc.filename}</p>}
        </div>
        {doc && !savable && (
          <Button asChild variant="outline" size="sm" className="shrink-0 rounded-full">
            <Link to={`/auteurs/${depot?.owner_id}`} aria-label="Contacter l'auteur"><Mail /> <span className="hidden sm:inline">Contacter l'auteur</span></Link>
          </Button>
        )}
        {doc && savable && (
          <Button variant="outline" size="sm" className="shrink-0 rounded-full" aria-label="Télécharger" onClick={() => download(doc.document_id)} disabled={!!busy}>
            <Download /> <span className="hidden sm:inline">Télécharger</span>
          </Button>
        )}
      </header>
      {failed ? (
        <div role="alert" className="grid flex-1 place-items-center px-6 text-center">
          <p className="max-w-sm">Ce document ne peut pas être affiché ici.{doc && savable ? " Téléchargez-le pour le lire." : ""}</p>
        </div>
      ) : doc && !savable ? (
        <ProtectedReader key={doc.document_id} depotId={depotId} documentId={String(doc.document_id)} onError={markBroken} />
      ) : file.data ? (
        <PdfReader key={doc?.document_id} file={file.data} onError={markBroken} />
      ) : (
        <p role="status" className="grid flex-1 animate-pulse place-items-center bg-secondary text-sm text-muted-foreground">Ouverture du document…</p>
      )}
    </div>
  )
}
