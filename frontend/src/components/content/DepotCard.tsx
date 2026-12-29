import { Link } from "react-router-dom"

import { AuthorBadges } from "@/components/author/AuthorBadges"
import { Counts } from "@/components/content/Counts"
import { ThesisCover } from "@/components/media/ThesisCover"
import { ShareDepot } from "@/components/share/ShareDepot"
import { fullName, levelLabel } from "@/lib/format"
import { depotPath } from "@/lib/share"
import type { Depot } from "@/services/admin.service"

/** One work in a list: its small book, and beside it what it is about, who wrote it and how much it is read. */
export function DepotCard({ depot }: { depot: Depot }) {
  const author = fullName(depot.owner)
  const publication = depot.kind === "PUBLICATION"
  const place = publication ? depot.research_unit : depot.institution
  const kind = publication ? "Publication" : levelLabel(depot.level) || "Mémoire"
  return (
    <article className="group relative flex h-full flex-col rounded-2xl border border-border bg-card p-4 transition-colors hover:border-foreground/30 active:bg-secondary/60">
      <div className="flex flex-1 gap-4">
        {/* The words of the cover are all beside it: read once is enough. */}
        <div aria-hidden className="w-24 shrink-0 transition-transform duration-300 group-hover:-rotate-2 sm:w-28">
          <ThesisCover title={depot.title} year={depot.defense_year} level={kind} institution={place} seed={String(depot.category_id ?? depot.depot_id)} />
        </div>
        <div className="flex min-w-0 flex-1 flex-col">
          <h3 className="line-clamp-3 leading-snug font-semibold tracking-normal break-words transition-colors group-hover:text-accent sm:text-[1.05rem]">
            {/* The link covers the whole card; the share button sits above it. */}
            <Link to={depotPath(depot)} className="after:absolute after:inset-0 after:rounded-2xl">{depot.title}</Link>
          </h3>
          {author && (
            <p className="mt-2 flex items-center gap-1 text-[0.95rem] font-medium">
              <span className="truncate">{author}</span>
              <AuthorBadges badges={depot.owner?.badges} />
            </p>
          )}
          {place && <p className="truncate text-sm text-muted-foreground">{place}</p>}
          <p className="truncate text-sm text-muted-foreground">{[kind, depot.defense_year, depot.category?.name].filter(Boolean).join(" · ")}</p>
        </div>
      </div>
      <div className="mt-4 flex items-center justify-between gap-2 border-t border-border pt-2">
        <Counts views={depot.view_count} downloads={depot.download_count} readOnly={depot.downloadable === false} />
        <ShareDepot depot={depot} compact className="relative z-10 -mr-2 shrink-0" />
      </div>
    </article>
  )
}
