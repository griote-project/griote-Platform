/** What the API accepts for the text of a work (MAX_UPLOAD_SIZE) and for a proof. */
export const MAX_DOCUMENT_MB = 50
export const MAX_PROOF_MB = 10

const isPdfName = (file: File) => file.name.toLowerCase().endsWith(".pdf")

/** A phone often gives a PDF no type at all: the name says what it is, and the API checks the content. */
export function withPdfType(file: File): File {
  return isPdfName(file) && file.type !== "application/pdf" ? new File([file], file.name, { type: "application/pdf", lastModified: file.lastModified }) : file
}

export const isPdf = (file: File) => file.type === "application/pdf" || isPdfName(file)

export const tooLarge = (file: File, megabytes: number) => file.size > megabytes * 1024 * 1024
