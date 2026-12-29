import { useEffect, useLayoutEffect, useRef, useState, type FormEvent } from "react"
import type { PDFDocumentProxy } from "pdfjs-dist"

import { PdfPage } from "@/components/reader/PdfPage"
import { Minus, Plus } from "@/components/icons"
import { Button } from "@/components/ui/button"
import { openPdf } from "@/lib/pdf"

const ZOOMS = [0.75, 1, 1.25, 1.5, 2, 2.5]
const MAX_WIDTH = 860

interface PdfReaderProps {
  file: Blob
  onError: () => void
}

/** Every page of a PDF, one under the other, drawn by the site itself: phones have no reader inside a web page. */
export function PdfReader({ file, onError }: PdfReaderProps) {
  const scroller = useRef<HTMLDivElement>(null)
  const [pdf, setPdf] = useState<{ document: PDFDocumentProxy; ratio: number } | null>(null)
  const [available, setAvailable] = useState(0)
  const [zoom, setZoom] = useState(1)
  const [page, setPage] = useState(1)
  const [typed, setTyped] = useState<string | null>(null)
  const failed = useRef(onError)
  /** Where the middle of the screen is: a page, and how far down it. */
  const place = useRef({ page: 1, depth: 0 })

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
        if (!left) setPdf({ document, ratio: view.height / view.width })
      } catch {
        if (!left) failed.current()
      }
    })()
    return () => {
      left = true
      void task?.destroy()
    }
  }, [file])

  useLayoutEffect(() => {
    const element = scroller.current
    if (!element) return
    const observer = new ResizeObserver(([entry]) => setAvailable(entry.contentRect.width))
    observer.observe(element)
    return () => observer.disconnect()
  }, [])

  const pageAt = (number: number) => scroller.current?.querySelector<HTMLElement>(`[data-page="${number}"]`)

  // The page that crosses the middle of the screen is the one being read.
  const follow = () => {
    const element = scroller.current
    if (!element || !pdf) return
    const middle = element.scrollTop + element.clientHeight / 2
    let low = 1
    let high = pdf.document.numPages
    while (low < high) {
      const half = Math.ceil((low + high) / 2)
      if ((pageAt(half)?.offsetTop ?? 0) <= middle) low = half
      else high = half - 1
    }
    const current = pageAt(low)
    if (current) place.current = { page: low, depth: (middle - current.offsetTop) / current.offsetHeight }
    setPage(low)
  }

  const goTo = (event: FormEvent) => {
    event.preventDefault()
    const wanted = Math.min(Math.max(Number(typed) || page, 1), pdf?.document.numPages ?? 1)
    const element = pageAt(wanted)
    if (element) scroller.current?.scrollTo({ top: element.offsetTop - 12 })
    setTyped(null)
  }

  const step = (direction: 1 | -1) => {
    setZoom((current) => ZOOMS[Math.min(Math.max(ZOOMS.indexOf(current) + direction, 0), ZOOMS.length - 1)])
  }

  const width = Math.floor(Math.min(available, MAX_WIDTH) * zoom)

  // Zooming or turning the phone changes the height of every page: stay on the line being read.
  useLayoutEffect(() => {
    const element = scroller.current
    const current = element?.querySelector<HTMLElement>(`[data-page="${place.current.page}"]`)
    if (!element || !current || (place.current.page === 1 && element.scrollTop === 0)) return
    element.scrollTop = current.offsetTop + place.current.depth * current.offsetHeight - element.clientHeight / 2
  }, [width])

  const total = pdf?.document.numPages ?? 0

  return (
    <div className="relative min-h-0 flex-1">
      <div ref={scroller} data-scroller onScroll={follow} tabIndex={0} role="region" aria-label="Pages du document" className="absolute inset-0 overflow-auto overscroll-contain bg-secondary px-2 pt-3 pb-24 outline-none sm:px-6">
        {!pdf && <p role="status" className="grid h-full animate-pulse place-items-center text-sm text-muted-foreground">Ouverture du document…</p>}
        {pdf && width > 0 && (
          <div className="flex w-max min-w-full flex-col gap-3">
            {Array.from({ length: total }, (_, index) => (
              <PdfPage key={index} pdf={pdf.document} number={index + 1} width={width} ratio={pdf.ratio} />
            ))}
          </div>
        )}
      </div>

      {pdf && (
        <div className="absolute bottom-[max(1rem,env(safe-area-inset-bottom))] left-1/2 flex -translate-x-1/2 items-center gap-1 rounded-full bg-ink p-1.5 text-white shadow-lg">
          <Button variant="ghost" size="icon" className="rounded-full text-white hover:bg-white/15 hover:text-white" aria-label="Réduire" disabled={zoom === ZOOMS[0]} onClick={() => step(-1)}><Minus /></Button>
          <form onSubmit={goTo} className="flex items-center gap-1.5 px-1 text-sm whitespace-nowrap tabular-nums">
            <input
              inputMode="numeric"
              aria-label="Aller à la page"
              value={typed ?? page}
              onFocus={(event) => event.target.select()}
              onChange={(event) => setTyped(event.target.value.replace(/\D/g, ""))}
              onBlur={() => setTyped(null)}
              className="h-8 w-12 rounded-md bg-white/15 text-center text-base outline-none focus:bg-white/25"
            />
            <span>sur {total}</span>
          </form>
          <Button variant="ghost" size="icon" className="rounded-full text-white hover:bg-white/15 hover:text-white" aria-label="Agrandir" disabled={zoom === ZOOMS.at(-1)} onClick={() => step(1)}><Plus /></Button>
        </div>
      )}
    </div>
  )
}
