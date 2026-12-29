import { useState } from "react"
import { Link, Navigate, useLocation, useParams } from "react-router-dom"
import { useQuery } from "@tanstack/react-query"

import { useAuth } from "@/auth/useAuth"
import { ArrowLeft, Download } from "@/components/icons"
import { PdfReader } from "@/components/reader/PdfReader"
import { Button } from "@/components/ui/button"
import { useDocumentDownload } from "@/hooks/useDocumentDownload"
import { usePageMeta } from "@/hooks/usePageMeta"
import { canRead, splitDocuments } from "@/lib/documents"
import { fetchDepotDocument, getDepotById } from "@/services/depot.service"

/** The work itself, full screen, read without leaving the site. */
export default function DepotReader() {
  const { id = "", documentId } = useParams()
  const { isAuthenticated, isLoading: checking } = useAuth()
  const location = useLocation()
  const { download, busy } = useDocumentDownload(id)
  const [broken, setBroken] = useState(false)

  const depot = useQuery({ queryKey: ["depot", id], queryFn: () => getDepotById(id), enabled: isAuthenticated })
  const { main, annexes } = splitDocuments(depot.data?.documents)
  const doc = documentId ? [main, ...annexes].find((item) => String(item?.document_id) === documentId) : main
  const readable = !!doc && canRead(doc)
  const file = useQuery({
    queryKey: ["depot-file", id, doc?.document_id],
    queryFn: () => fetchDepotDocument(id, doc!.document_id),
    enabled: isAuthenticated && readable,
    staleTime: Infinity,
    retry: 1,
  })
  usePageMeta(depot.data ? `${depot.data.title} — Lecture` : "Lecture — Griote Project")

  if (checking) return null
  if (!isAuthenticated) return <Navigate to="/connexion" replace state={{ from: location }} />

  const failed = broken || depot.isError || file.isError || (!!depot.data && !readable)
  return (
    <div className="flex h-dvh flex-col bg-background">
      <header className="flex items-center gap-2 border-b border-border px-2 py-2 pt-[max(0.5rem,env(safe-area-inset-top))] sm:px-4">
        <Button asChild variant="ghost" size="icon" className="shrink-0 rounded-full">
          <Link to={`/depots/${id}`} aria-label="Revenir à la présentation"><ArrowLeft /></Link>
        </Button>
        <div className="min-w-0 flex-1">
          <h1 className="truncate text-base leading-tight font-semibold tracking-normal">{depot.data?.title ?? "Lecture"}</h1>
          {documentId && doc && <p className="truncate text-xs text-muted-foreground">{doc.filename}</p>}
        </div>
        {doc && (
          <Button variant="outline" size="sm" className="shrink-0 rounded-full" aria-label="Télécharger" onClick={() => download(doc.document_id)} disabled={!!busy}>
            <Download /> <span className="hidden sm:inline">Télécharger</span>
          </Button>
        )}
      </header>
      {failed ? (
        <div role="alert" className="grid flex-1 place-items-center px-6 text-center">
          <p className="max-w-sm">Ce document ne peut pas être affiché ici.{doc ? " Téléchargez-le pour le lire." : ""}</p>
        </div>
      ) : file.data ? (
        <PdfReader key={doc?.document_id} file={file.data} onError={() => setBroken(true)} />
      ) : (
        <p role="status" className="grid flex-1 animate-pulse place-items-center bg-secondary text-sm text-muted-foreground">Ouverture du document…</p>
      )}
    </div>
  )
}
