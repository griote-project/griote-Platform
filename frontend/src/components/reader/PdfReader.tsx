import { useEffect, useRef, useState } from "react"
import type { PDFDocumentProxy } from "pdfjs-dist"

import { PagedReader } from "@/components/reader/PagedReader"
import { PdfPage } from "@/components/reader/PdfPage"
import { openPdf } from "@/lib/pdf"

interface PdfReaderProps {
  file: Blob
  onError: () => void
}

/** A PDF drawn by the site itself: phones have no reader inside a web page. */
export function PdfReader({ file, onError }: PdfReaderProps) {
  const [pdf, setPdf] = useState<{ document: PDFDocumentProxy; count: number; ratio: number } | null>(null)
  const failed = useRef(onError)

  useEffect(() => {
    failed.current = onError
  }, [onError])

  useEffect(() => {
    let task: ReturnType<typeof openPdf> | undefined
    let left = false
    void (async () => {
      try {
        const data = await file.arrayBuffer()
        if (left) return
        task = openPdf(data)
        const document = await task.promise
        const view = (await document.getPage(1)).getViewport({ scale: 1 })
        if (!left) setPdf({ document, count: document.numPages, ratio: view.height / view.width })
      } catch {
        if (!left) failed.current()
      }
    })()
    return () => {
      left = true
      void task?.destroy()
    }
  }, [file])

  return (
    <PagedReader
      sheet={pdf}
      renderPage={(number, width, ratio) => pdf && <PdfPage pdf={pdf.document} number={number} width={width} ratio={ratio} />}
    />
  )
}
