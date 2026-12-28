import { cn } from "@/lib/utils"
import type { WorkBadge } from "@/types/author"

const colour: Record<WorkBadge, string> = { THESIS: "text-accent", PUBLICATION: "text-publication" }

const ORDER: WorkBadge[] = ["THESIS", "PUBLICATION"]

function label(badges: WorkBadge[]): string {
  if (badges.length > 1) return "A publié un mémoire et un article de recherche"
  return badges[0] === "THESIS" ? "A publié un mémoire" : "A publié un article de recherche"
}

interface AuthorBadgesProps {
  badges?: WorkBadge[]
  className?: string
}

/**
 * The seal beside a name: one colour for a thesis, another for a research paper. With both, the second
 * covers half of the first. Sized in em, so it follows the text it sits next to.
 */
export function AuthorBadges({ badges, className }: AuthorBadgesProps) {
  const shown = ORDER.filter((badge) => badges?.includes(badge))
  if (shown.length === 0) return null
  return (
    <span role="img" aria-label={label(shown)} title={label(shown)} className={cn("inline-flex shrink-0 items-center align-[-0.2em]", className)}>
      {shown.map((badge, index) => (
        <svg key={badge} viewBox="0 0 24 24" aria-hidden className={cn("size-[1.2em]", colour[badge], index > 0 && "-ml-[0.6em]")}>
          <path
            d="M3.85 8.62a4 4 0 0 1 4.78-4.77 4 4 0 0 1 6.74 0 4 4 0 0 1 4.78 4.78 4 4 0 0 1 0 6.74 4 4 0 0 1-4.77 4.78 4 4 0 0 1-6.75 0 4 4 0 0 1-4.78-4.77 4 4 0 0 1 0-6.76Z"
            fill="currentColor"
            stroke="white"
            strokeWidth="1.5"
          />
          <path d="m8.4 12.2 2.4 2.4 4.8-4.9" fill="none" stroke="white" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
      ))}
    </span>
  )
}
