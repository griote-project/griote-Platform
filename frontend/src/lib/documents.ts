import type { Document } from "@/types/document"

const isPdf = (doc: Document) => (doc.file_type ?? "").includes("pdf") || doc.filename.toLowerCase().endsWith(".pdf")

/**
 * The text of the work and what comes with it. The deposit form asks for the full text first, so the
 * oldest PDF is the work itself and every later file is an annex.
 */
export function splitDocuments(documents: Document[] = []): { main?: Document; annexes: Document[] } {
  // The API gives the newest first: reversed before a stable sort, files sent in the same second keep their order.
  const oldestFirst = [...documents].reverse().sort((a, b) => a.created_at.localeCompare(b.created_at))
  const main = oldestFirst.find(isPdf) ?? oldestFirst[0]
  return { main, annexes: oldestFirst.filter((doc) => doc !== main) }
}

export const canRead = isPdf
