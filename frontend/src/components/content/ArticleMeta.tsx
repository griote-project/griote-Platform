import { Clock } from "@/components/icons"
import { formatDate } from "@/lib/format"
import type { Article } from "@/types/article"

/** When an article was published and how long it takes to read. */
export function ArticleMeta({ article }: { article: Article }) {
  return (
    <p className="flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-muted-foreground">
      {formatDate(article.published_at ?? article.created_at)}
      {article.read_time_minutes ? (
        <span className="flex items-center gap-1">
          <Clock className="size-3.5" />
          {article.read_time_minutes} min
        </span>
      ) : null}
    </p>
  )
}
