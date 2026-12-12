import { Clock } from "@/components/icons"
import { Badge } from "@/components/ui/badge"

type Tone = "gold" | "blue" | "success" | "secondary" | "destructive"

const statuses: Record<string, { label: string; tone: Tone }> = {
  DRAFT: { label: "Brouillon", tone: "secondary" },
  PENDING: { label: "En vérification", tone: "gold" },
  CHANGES_REQUESTED: { label: "À compléter", tone: "gold" },
  PUBLISHED: { label: "Publié", tone: "success" },
  REJECTED: { label: "Refusé", tone: "destructive" },
  ARCHIVED: { label: "Archivé", tone: "secondary" },
}

/** The state of a thesis, an article or an announcement, in words an author understands. */
export function StatusBadge({ status }: { status: string }) {
  if (status === "SCHEDULED") {
    return (
      <Badge variant="outline" className="border-accent/50 text-gold-deep">
        <Clock className="size-3" /> Programmé
      </Badge>
    )
  }
  const known = statuses[status] ?? { label: status, tone: "secondary" as Tone }
  return <Badge variant={known.tone}>{known.label}</Badge>
}
