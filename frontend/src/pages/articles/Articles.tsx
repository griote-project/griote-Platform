import { useMemo } from "react"
import { Link, useSearchParams } from "react-router-dom"

import { ArticleCard } from "@/components/content/ArticleCard"
import { Cover } from "@/components/content/Cover"
import { EmptyState } from "@/components/content/EmptyState"
import { PageHeader } from "@/components/content/PageHeader"
import { ArrowRight } from "@/components/icons"
import { Reveal, Stagger, StaggerItem } from "@/components/motion/primitives"
import { usePublishedArticles } from "@/hooks/useContent"
import { usePageMeta } from "@/hooks/usePageMeta"
import { formatDate } from "@/lib/format"
import { cn } from "@/lib/utils"
import { ArticleGridSkeleton, LeadArticleSkeleton } from "@/components/skeletons/ContentSkeletons"

const kinds = [
  { value: "education", label: "Éducation" },
  { value: "information", label: "Information" },
  { value: "training", label: "Formation" },
  { value: "other", label: "Autres" },
]

export default function Articles() {
  usePageMeta("Blog — Griote Project", "Articles de l'équipe de Griote Project : éducation, information et formation pour les étudiants et chercheurs africains en technologies.")
  const [params, setParams] = useSearchParams()
  const { data: articles = [], isLoading } = usePublishedArticles()
  const kind = params.get("type")

  const list = useMemo(() => articles.filter((article) => !kind || article.kind === kind), [articles, kind])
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
                onClick={() => setParams(item.value ? { type: item.value } : {}, { replace: true })}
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
      <div className="mx-auto max-w-7xl px-5 py-6 sm:px-8 sm:py-8">
        {isLoading && (
          <>
            <LeadArticleSkeleton />
            <ArticleGridSkeleton />
          </>
        )}

        {lead && (
          <Reveal>
            <Link to={`/articles/${lead.article_id}`} className="group mb-10 grid overflow-hidden rounded-3xl bg-secondary lg:grid-cols-[1.35fr_1fr]">
              <div className="aspect-[16/9] overflow-hidden lg:aspect-auto lg:min-h-[19rem]">
                <div className="size-full transition-transform duration-700 ease-out-expo group-hover:scale-[1.03]">
                  <Cover src={lead.cover_image_url} title={lead.title} />
                </div>
              </div>
              <div className="flex flex-col justify-center gap-3 p-6 sm:p-8">
                <p className="text-sm"><span className="rounded-full bg-gold-soft px-2.5 py-0.5 text-xs font-semibold text-gold-deep">{lead.category?.name ?? "À la une"}</span></p>
                <h2 className="text-2xl transition-colors group-hover:text-accent sm:text-[2.2rem]">{lead.title}</h2>
                {lead.subtitle && <p className="text-lg text-muted-foreground">{lead.subtitle}</p>}
                <p className="text-sm text-muted-foreground">{formatDate(lead.published_at ?? lead.created_at)}</p>
                <span className="mt-2 inline-flex items-center gap-1.5 font-semibold text-primary">
                  Lire l'article <ArrowRight className="size-4 transition-transform duration-300 ease-out-expo group-hover:translate-x-1" />
                </span>
              </div>
            </Link>
          </Reveal>
        )}

        <Stagger className="grid gap-x-6 gap-y-10 sm:grid-cols-2 lg:grid-cols-3">
          {rest.map((article) => (
            <StaggerItem key={article.article_id}>
              <ArticleCard article={article} />
            </StaggerItem>
          ))}
        </Stagger>

        {!isLoading && list.length === 0 && <EmptyState title="Aucun article pour l'instant" text="Revenez bientôt, l'équipe publie régulièrement." />}
      </div>
    </>
  )
}
