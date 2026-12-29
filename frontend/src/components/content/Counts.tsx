import { BookOpen, Download, Eye } from "@/components/icons"
import { cn } from "@/lib/utils"

const count = (value: number, word: string) => `${value.toLocaleString("fr-FR")} ${word}${value > 1 ? "s" : ""}`

interface CountsProps {
  views?: number
  downloads?: number
  /** The author only allows reading on the site: a count of downloads would mean nothing. */
  readOnly?: boolean
  className?: string
}

/** How much a work is read. */
export function Counts({ views = 0, downloads = 0, readOnly, className }: CountsProps) {
  return (
    <p className={cn("flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-muted-foreground", className)}>
      <span className="inline-flex items-center gap-1.5"><Eye className="size-4" /> {count(views, "consultation")}</span>
      {readOnly
        ? <span className="inline-flex items-center gap-1.5"><BookOpen className="size-4" /> En ligne seulement</span>
        : <span className="inline-flex items-center gap-1.5"><Download className="size-4" /> {count(downloads, "téléchargement")}</span>}
    </p>
  )
}
