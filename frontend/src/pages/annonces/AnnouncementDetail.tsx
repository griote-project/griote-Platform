import { Link, useParams } from "react-router-dom"
import { useQuery } from "@tanstack/react-query"

import { DetailBand } from "@/components/content/DetailBand"
import { EmptyState } from "@/components/content/EmptyState"
import { SplitWords } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { usePageMeta } from "@/hooks/usePageMeta"
import { assetUrl } from "@/lib/assets"
import { excerpt, formatDate } from "@/lib/format"
import { useFallbackPhoto } from "@/lib/site/content"
import { getAnnouncementById } from "@/services/announcement.service"
import { sanitizeHtml } from "@/lib/sanitize"
import { DetailSkeleton } from "@/components/skeletons/ContentSkeletons"

export default function AnnouncementDetail() {
  const { id = "" } = useParams()
  const fallbackPhoto = useFallbackPhoto()
  const { data: announcement, isLoading, isError } = useQuery({ queryKey: ["announcement", id], queryFn: () => getAnnouncementById(Number(id)) })
  usePageMeta(announcement ? `${announcement.title} — Griote Project` : "Annonces — Griote Project", announcement ? excerpt(announcement.content, 160) : undefined)

  if (isLoading) return <DetailSkeleton narrow />
  if (isError || !announcement) {
    return (
      <div className="pt-20"><EmptyState
        title="Cette annonce est introuvable"
        action={
          <Button asChild variant="outline">
            <Link to="/annonces">Retour aux annonces</Link>
          </Button>
        }
      /></div>
    )
  }

  return (
    <article>
      <DetailBand back={{ to: "/annonces", label: "Annonces" }} src={assetUrl(announcement.cover_image_url) ?? fallbackPhoto(announcement.title)} field="news.photo" className="max-w-3xl">
        <p className="mb-3 text-sm text-white/70">{formatDate(announcement.published_at ?? announcement.created_at)}</p>
        <SplitWords text={announcement.title} as="h1" className="text-[2rem] leading-[1.02] text-white sm:text-[3.2rem]" />
      </DetailBand>
      <div className="mx-auto max-w-3xl px-5 py-10 sm:px-8 sm:py-14">
        <div className="prose-article" dangerouslySetInnerHTML={{ __html: sanitizeHtml(announcement.content) }} />
      </div>
    </article>
  )
}
