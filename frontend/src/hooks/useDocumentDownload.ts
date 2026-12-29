import { useState } from "react"
import { toast } from "sonner"

import { apiMessage } from "@/lib/errors"
import { downloadDepotDocument } from "@/services/depot.service"

/** Saves a file of a depot and says so; `busy` is the document on its way. */
export function useDocumentDownload(depotId: string) {
  const [busy, setBusy] = useState<string | null>(null)
  const download = async (documentId: string) => {
    setBusy(documentId)
    try {
      await downloadDepotDocument(depotId, documentId)
      toast.success("Téléchargement lancé : le fichier arrive dans vos téléchargements.")
    } catch (error) {
      toast.error(apiMessage(error, "Le téléchargement a échoué. Réessayez dans un instant."))
    } finally {
      setBusy(null)
    }
  }
  return { download, busy }
}
