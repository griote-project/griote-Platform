import { readFileSync, readdirSync } from "node:fs"
import { createRequire } from "node:module"
import { dirname, join } from "node:path"
import type { Plugin } from "vite"

const root = dirname(createRequire(import.meta.url).resolve("pdfjs-dist/package.json"))

/** The fonts a PDF may name without carrying, and the decoders of scanned pages. */
const FILES = [
  ...readdirSync(join(root, "standard_fonts")).map((name) => `standard_fonts/${name}`),
  ...readdirSync(join(root, "wasm")).filter((name) => /^(jbig2|openjpeg|qcms)/.test(name) || name.startsWith("LICENSE")).map((name) => `wasm/${name}`),
]

/** Puts the files the PDF reader asks for at run time under /pdfjs/, from the installed package: no copy to keep in step. */
export function pdfAssets(): Plugin {
  return {
    name: "pdf-assets",
    configureServer(server) {
      server.middlewares.use("/pdfjs", (request, response, next) => {
        const name = (request.url ?? "").split("?")[0].slice(1)
        if (!FILES.includes(name)) return next()
        if (name.endsWith(".js")) response.setHeader("Content-Type", "text/javascript")
        response.end(readFileSync(join(root, name)))
      })
    },
    generateBundle() {
      for (const name of FILES) this.emitFile({ type: "asset", fileName: `pdfjs/${name}`, source: readFileSync(join(root, name)) })
    },
  }
}
