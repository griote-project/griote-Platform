// The legacy build also runs in the older browsers of many phones.
import { getDocument, GlobalWorkerOptions, type PDFDocumentLoadingTask } from "pdfjs-dist/legacy/build/pdf.min.mjs"
import workerUrl from "pdfjs-dist/legacy/build/pdf.worker.min.mjs?worker&url"

GlobalWorkerOptions.workerSrc = workerUrl

export function openPdf(data: ArrayBuffer): PDFDocumentLoadingTask {
  return getDocument({ data, standardFontDataUrl: "/pdfjs/standard_fonts/", wasmUrl: "/pdfjs/wasm/" })
}
