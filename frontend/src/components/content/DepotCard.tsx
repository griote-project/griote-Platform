import { Link } from "react-router-dom"
import { m } from "motion/react"

import { AuthorBadges } from "@/components/author/AuthorBadges"
import { ThesisCover } from "@/components/media/ThesisCover"
import { fullName, levelLabel } from "@/lib/format"
import type { Depot } from "@/services/admin.service"

interface DepotCardProps {
  depot: Depot
}

/** One thesis in a grid: the cover first, then title, author and place on two lines. */
export function DepotCard({ depot }: DepotCardProps) {
  const author = fullName(depot.owner)
  const publication = depot.kind === "PUBLICATION"
  const place = publication ? depot.research_unit : depot.institution
  const level = publication ? "Publication" : levelLabel(depot.level)
  const meta = [publication ? null : level, depot.defense_year, place].filter(Boolean).join(" · ")
  return (
    <Link to={`/depots/${depot.depot_id}`} className="group block">
      <m.div whileHover={{ y: -8, rotate: -1.5 }} whileTap={{ scale: 0.98 }} transition={{ type: "spring", stiffness: 340, damping: 22 }}>
        <ThesisCover title={depot.title} year={depot.defense_year} level={level} institution={place} seed={String(depot.category_id ?? depot.depot_id)} />
      </m.div>
      <h3 className="mt-3 line-clamp-2 text-[0.95rem] leading-snug font-semibold tracking-normal transition-colors group-hover:text-accent">{depot.title}</h3>
      {author && (
        <p className="mt-0.5 flex items-center gap-1 text-sm">
          <span className="truncate">{author}</span>
          <AuthorBadges badges={depot.owner?.badges} />
        </p>
      )}
      {meta && <p className="truncate text-xs text-muted-foreground">{meta}</p>}
    </Link>
  )
}
