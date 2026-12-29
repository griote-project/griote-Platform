import { useEffect, useState } from "react"
import { useQuery } from "@tanstack/react-query"

import { PagedReader } from "@/components/reader/PagedReader"
import { PicturePage } from "@/components/reader/PicturePage"
import { getDepotPages } from "@/services/depot.service"

interface ProtectedReaderProps {
  depotId: string
  documentId: string
  onError: () => void
}

const COVERED_MS = 1500

/**
 * Reads a work whose author forbids downloads. No website can stop a phone or a system from taking a picture of
 * the screen: what protects the work is that the file never leaves the server and that each page carries the
 * reader's name. The rest here (hidden when the window is left, no copy, no print) only discourages.
 */
export function ProtectedReader({ depotId, documentId, onError }: ProtectedReaderProps) {
  const [covered, setCovered] = useState(false)
  const { data: sheet, isError } = useQuery({
    queryKey: ["depot-pages", depotId, documentId],
    queryFn: () => getDepotPages(depotId, documentId),
    staleTime: Infinity,
    retry: 1,
  })

  useEffect(() => {
    if (isError) onError()
  }, [isError, onError])

  useEffect(() => {
    let timer: number | undefined
    const cover = () => setCovered(true)
    const uncover = () => {
      if (document.visibilityState === "visible" && document.hasFocus()) setCovered(false)
    }
    const onVisibility = () => (document.visibilityState === "visible" ? uncover() : cover())
    const onKey = (event: KeyboardEvent) => {
      const combined = event.ctrlKey || event.metaKey
      if (combined && ["p", "s", "c"].includes(event.key.toLowerCase())) event.preventDefault()
      if (event.key === "PrintScreen" || (event.metaKey && event.shiftKey)) {
        cover()
        window.clearTimeout(timer)
        timer = window.setTimeout(uncover, COVERED_MS)
      }
    }
    window.addEventListener("blur", cover)
    window.addEventListener("focus", uncover)
    document.addEventListener("visibilitychange", onVisibility)
    window.addEventListener("keydown", onKey)
    window.addEventListener("keyup", onKey)
    return () => {
      window.clearTimeout(timer)
      window.removeEventListener("blur", cover)
      window.removeEventListener("focus", uncover)
      document.removeEventListener("visibilitychange", onVisibility)
      window.removeEventListener("keydown", onKey)
      window.removeEventListener("keyup", onKey)
    }
  }, [])

  return (
    <div className="relative flex min-h-0 flex-1 flex-col select-none [-webkit-touch-callout:none] print:hidden" onContextMenu={(event) => event.preventDefault()} onDragStart={(event) => event.preventDefault()}>
      <PagedReader
        sheet={sheet}
        renderPage={(number, width, ratio) => <PicturePage depotId={depotId} documentId={documentId} number={number} width={width} ratio={ratio} />}
      />
      {covered && (
        <button type="button" onClick={() => setCovered(false)} className="absolute inset-0 z-10 grid place-items-center bg-ink px-6 text-center font-medium text-white">
          Lecture masquée. Touchez pour reprendre.
        </button>
      )}
    </div>
  )
}
