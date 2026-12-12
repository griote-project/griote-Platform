import { useMemo } from "react"
import { Link, useSearchParams } from "react-router-dom"

import { ArticleMeta } from "@/components/content/ArticleMeta"
import { ArticleRow } from "@/components/content/ArticleRow"
import { Cover } from "@/components/content/Cover"
import { EmptyState } from "@/components/content/EmptyState"
import { PageHeader } from "@/components/content/PageHeader"
import { Reveal, Stagger, StaggerItem } from "@/components/motion/primitives"
import { ArticleRowsSkeleton, LeadArticleSkeleton } from "@/components/skeletons/ContentSkeletons"
import { usePublishedArticles } from "@/hooks/useContent"
import { usePageMeta } from "@/hooks/usePageMeta"
import { cn } from "@/lib/utils"
import type { Article } from "@/types/article"

const kinds = [
  { value: "education", label: "Éducation" },
  { value: "information", label: "Information" },
  { value: "training", label: "Formation" },
  { value: "other", label: "Autres" },
]

const dateOf = (article: Article) => article.published_at ?? article.created_at

interface DomainsProps {
  domains: { id: string; name: string }[]
  selected: string | null
  onSelect: (id: string | null) => void
  className?: string
}

function Domains({ domains, selected, onSelect, className }: DomainsProps) {
  return (
    <div role="group" aria-label="Domaine" className={cn("flex gap-2", className)}>
      {domains.map((domain) => {
        const active = domain.id === selected
        return (
          <button
            key={domain.id}
            type="button"
            aria-pressed={active}
            data-ripple=""
            onClick={() => onSelect(active ? null : domain.id)}
            className={cn(
              "shrink-0 rounded-full border px-3.5 py-1.5 text-sm font-medium transition-[background-color,color,border-color,transform] duration-200 active:scale-95",
              active ? "border-ink bg-ink text-white" : "border-input text-foreground/80 hover:border-foreground/40",
            )}
          >
            {domain.name}
          </button>
        )
      })}
    </div>
  )
}

function Lead({ article }: { article: Article }) {
  return (
    <Link to={`/articles/${article.article_id}`} className="group flex flex-col gap-4">
      <div className="aspect-[16/9] overflow-hidden rounded-3xl bg-secondary lg:aspect-[2/1]">
        <div className="size-full transition-transform duration-700 ease-out-expo group-hover:scale-[1.03]">
          <Cover src={article.cover_image_url} title={article.title} />
        </div>
      </div>
      <div className="flex flex-col gap-2.5">
        <p className="text-xs font-semibold tracking-wide text-accent uppercase">{article.category?.name ?? "Blog"}</p>
        <h2 className="text-[1.75rem] leading-tight transition-colors group-hover:text-accent sm:text-[2.5rem]">{article.title}</h2>
        {article.subtitle && <p className="max-w-2xl text-lg text-muted-foreground">{article.subtitle}</p>}
        <ArticleMeta article={article} />
      </div>
    </Link>
  )
}

export default function Articles() {
  usePageMeta("Blog — Griote Project", "Articles de l'équipe de Griote Project : éducation, information et formation pour les étudiants et chercheurs africains en technologies.")
  const [params, setParams] = useSearchParams()
  const { data: articles = [], isLoading } = usePublishedArticles()
  const kind = params.get("type")
  const domain = params.get("domaine")

  const filter = (key: string, value: string | null) =>
    setParams(
      (previous) => {
        const next = new URLSearchParams(previous)
        if (value) next.set(key, value)
        else next.delete(key)
        return next
      },
      { replace: true },
    )

  const list = useMemo(
    () =>
      articles
        .filter((article) => (!kind || article.kind === kind) && (!domain || String(article.category_id) === domain))
        .sort((a, b) => dateOf(b).localeCompare(dateOf(a))),
    [articles, kind, domain],
  )
  const domains = useMemo(
    () => [...new Map(articles.flatMap((article) => (article.category ? [[String(article.category_id), article.category.name] as const] : [])))].map(([id, name]) => ({ id, name })),
    [articles],
  )
  const mostRead = useMemo(() => [...articles].sort((a, b) => b.view_count - a.view_count).slice(0, 4), [articles])
  const [lead, ...rest] = list

  return (
    <>
      <PageHeader site="articles">
        <div className="scrollbar-none -mx-5 flex gap-2 overflow-x-auto px-5 sm:mx-0 sm:px-0" role="tablist" aria-label="Type d'article">
          {[{ value: "", label: "Tous" }, ...kinds].map((item) => {
            const active = (kind ?? "") === item.value
            return (
              <button
                key={item.value}
                role="tab"
                aria-selected={active}
                onClick={() => filter("type", item.value || null)}
                className={cn(
                  "shrink-0 rounded-full border px-4 py-2 text-sm font-medium transition-[background-color,color,border-color,transform] duration-200 active:scale-95",
                  active ? "border-white bg-white text-ink" : "border-white/30 text-white/85 hover:border-white/70",
                )}
              >
                {item.label}
              </button>
            )
          })}
        </div>
      </PageHeader>
      <div className="mx-auto grid max-w-7xl items-start gap-12 px-5 py-6 sm:px-8 sm:py-10 lg:grid-cols-[minmax(0,1fr)_19rem] lg:gap-16">
        <div className="min-w-0">
          <Domains domains={domains} selected={domain} onSelect={(id) => filter("domaine", id)} className="scrollbar-none -mx-5 mb-5 overflow-x-auto px-5 lg:hidden" />

          {isLoading && (
            <>
              <LeadArticleSkeleton />
              <ArticleRowsSkeleton />
            </>
          )}

          {lead && (
            <Reveal key={lead.article_id}>
              <Lead article={lead} />
            </Reveal>
          )}

          {rest.length > 0 && (
            <Stagger className="mt-6 divide-y divide-border border-t border-border">
              {rest.map((article) => (
                <StaggerItem key={article.article_id}>
                  <ArticleRow article={article} />
                </StaggerItem>
              ))}
            </Stagger>
          )}

          {!isLoading && list.length === 0 && <EmptyState title="Aucun article pour l'instant" text="Revenez bientôt, l'équipe publie régulièrement." />}
        </div>

        {articles.length > 0 && (
          <aside className="flex flex-col gap-10 lg:sticky lg:top-24">
            <div className="hidden lg:block">
              <h2 className="mb-3 font-sans text-sm font-semibold tracking-[0.14em] text-muted-foreground uppercase">Domaines</h2>
              <Domains domains={domains} selected={domain} onSelect={(id) => filter("domaine", id)} className="flex-wrap" />
            </div>
            <div>
              <h2 className="mb-1 font-sans text-sm font-semibold tracking-[0.14em] text-muted-foreground uppercase">Les plus lus</h2>
              <ul className="divide-y divide-border">
                {mostRead.map((article) => (
                  <li key={article.article_id}>
                    <Link to={`/articles/${article.article_id}`} data-ripple="" className="group flex flex-col gap-1 rounded-xl py-3.5">
                      <span className="line-clamp-2 leading-snug font-semibold transition-colors group-hover:text-accent">{article.title}</span>
                      <span className="text-sm text-muted-foreground">{article.category?.name ?? "Blog"}</span>
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          </aside>
        )}
      </div>
    </>
  )
}
