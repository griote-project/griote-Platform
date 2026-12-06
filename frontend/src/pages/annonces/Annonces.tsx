import { Link } from "react-router-dom"

import { AnnouncementCard } from "@/components/content/AnnouncementCard"
import { Cover } from "@/components/content/Cover"
import { EmptyState } from "@/components/content/EmptyState"
import { PageHeader } from "@/components/content/PageHeader"
import { ArrowRight, Pin } from "@/components/icons"
import { Reveal, Stagger, StaggerItem } from "@/components/motion/primitives"
import { useAnnouncements } from "@/hooks/useContent"
import { usePageMeta } from "@/hooks/usePageMeta"
import { excerpt, formatDate } from "@/lib/format"
import { AnnouncementListSkeleton } from "@/components/skeletons/ContentSkeletons"

export default function Annonces() {
  usePageMeta("Annonces — Griote Project", "Les nouvelles, appels et événements de Griote Project.")
  const { data: announcements = [], isLoading } = useAnnouncements()
  const featured = announcements.find((item) => item.is_featured)
  const others = announcements.filter((item) => item !== featured)

  return (
    <>
      <PageHeader site="news" />
      <div className="mx-auto max-w-7xl px-5 py-6 sm:px-8 sm:py-8">
        {isLoading && <AnnouncementListSkeleton />}

        {featured && (
          <Reveal>
            <Link
              to={`/annonces/${featured.announcement_id}`}
              className="group relative mb-6 grid overflow-hidden rounded-3xl bg-ink text-white md:grid-cols-[1fr_0.9fr]"
            >
              <div className="flex flex-col gap-4 p-7 sm:p-10">
                <p className="flex items-center gap-2 text-sm font-medium text-accent">
                  <Pin className="size-4" /> À la une · {formatDate(featured.published_at ?? featured.created_at)}
                </p>
                <h2 className="text-3xl text-white sm:text-4xl">{featured.title}</h2>
                <p className="text-white/75">{excerpt(featured.content, 220)}</p>
                <span className="mt-2 inline-flex items-center gap-1.5 font-semibold text-accent">
                  Lire <ArrowRight className="size-4 transition-transform duration-300 ease-out-expo group-hover:translate-x-1" />
                </span>
              </div>
              <div className="hidden min-h-56 md:block">
                <Cover src={featured.cover_image_url} title={featured.title} />
              </div>
            </Link>
          </Reveal>
        )}

        <Stagger className="grid grid-cols-1 gap-4 lg:grid-cols-2">
          {others.map((announcement) => (
            <StaggerItem key={announcement.announcement_id}>
              <AnnouncementCard announcement={announcement} />
            </StaggerItem>
          ))}
        </Stagger>

        {!isLoading && announcements.length === 0 && <EmptyState title="Aucune annonce pour le moment" />}
      </div>
    </>
  )
}
