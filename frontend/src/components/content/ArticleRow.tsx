import { Link } from "react-router-dom"

import type { Article } from "@/types/article"

import { ArticleMeta } from "./ArticleMeta"
import { Cover } from "./Cover"

interface ArticleRowProps {
  article: Article
}

/** An article as a line to scan: its words, then a small picture. */
export function ArticleRow({ article }: ArticleRowProps) {
  return (
    <Link to={`/articles/${article.article_id}`} data-ripple="" className="group flex items-start gap-4 rounded-2xl py-5 sm:gap-7">
      <div className="flex min-w-0 flex-1 flex-col gap-2">
        <p className="text-xs font-semibold tracking-wide text-accent uppercase">{article.category?.name ?? "Blog"}</p>
        <h3 className="line-clamp-3 text-lg leading-snug transition-colors group-hover:text-accent sm:text-2xl">{article.title}</h3>
        {article.subtitle && <p className="hidden text-muted-foreground sm:line-clamp-2">{article.subtitle}</p>}
        <ArticleMeta article={article} />
      </div>
      <div className="size-24 shrink-0 overflow-hidden rounded-xl bg-secondary sm:h-32 sm:w-48">
        <div className="size-full transition-transform duration-700 ease-out-expo group-hover:scale-[1.06]">
          <Cover src={article.cover_image_url} title={article.title} />
        </div>
      </div>
    </Link>
  )
}
