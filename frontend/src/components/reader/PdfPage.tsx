import { useEffect, useRef, useState } from "react"
import type { PDFDocumentProxy } from "pdfjs-dist"

/** Phones refuse to draw a canvas much larger than this. */
const MAX_PIXELS = 12_000_000

interface PdfPageProps {
  pdf: PDFDocumentProxy
  number: number
  width: number
  /** Height over width of the first page, until this one is known. */
  ratio: number
}

/** One page, drawn when the reader comes near it and released once far: a long thesis stays light on a phone. */
export function PdfPage({ pdf, number, width, ratio: guess }: PdfPageProps) {
  const holder = useRef<HTMLDivElement>(null)
  const canvas = useRef<HTMLCanvasElement>(null)
  const [near, setNear] = useState(false)
  const [ratio, setRatio] = useState(guess)

  useEffect(() => {
    const element = holder.current
    if (!element) return
    const observer = new IntersectionObserver(([entry]) => setNear(entry.isIntersecting), {
      // The margin only applies to the element that scrolls, not to the window around it.
      root: element.closest("[data-scroller]"),
      rootMargin: "1000px 0px",
    })
    observer.observe(element)
    return () => observer.disconnect()
  }, [])

  useEffect(() => {
    const target = canvas.current
    if (!near || !target) return
    let cancelled = false
    let stop: (() => void) | undefined
    void pdf
      .getPage(number)
      .then((page) => {
        if (cancelled) return
        const base = page.getViewport({ scale: 1 })
        setRatio(base.height / base.width)
        const cssArea = (width * width * base.height) / base.width
        const density = Math.min(window.devicePixelRatio || 1, 2, Math.sqrt(MAX_PIXELS / cssArea))
        const viewport = page.getViewport({ scale: (width / base.width) * density })
        target.width = Math.floor(viewport.width)
        target.height = Math.floor(viewport.height)
        const task = page.render({ canvas: target, viewport })
        stop = () => task.cancel()
        return task.promise
      })
      // A page left before it was drawn is cancelled: nothing to tell the reader.
      .catch(() => undefined)
    return () => {
      cancelled = true
      stop?.()
      target.width = 0
      target.height = 0
    }
  }, [pdf, number, width, near])

  return (
    <div ref={holder} data-page={number} className="mx-auto bg-white shadow-sm" style={{ width, height: width * ratio }}>
      <canvas ref={canvas} role="img" aria-label={`Page ${number}`} className="block size-full" />
    </div>
  )
}
