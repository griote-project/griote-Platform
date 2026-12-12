import { useState } from "react"
import { Link } from "react-router-dom"

import { AnnouncementCard } from "@/components/content/AnnouncementCard"
import { Cover } from "@/components/content/Cover"
import { EmptyState } from "@/components/content/EmptyState"
import { PageHeader } from "@/components/content/PageHeader"
import { ArrowRight, Pin } from "@/components/icons"
import { Reveal, Stagger, StaggerItem } from "@/components/motion/primitives"
import { AnnouncementListSkeleton } from "@/components/skeletons/ContentSkeletons"
import { useAnnouncements } from "@/hooks/useContent"
import { usePageMeta } from "@/hooks/usePageMeta"
import { excerpt, formatDate, formatMonthYear } from "@/lib/format"
import type { Announcement } from "@/types/announcement"

const WEEK = 7 * 86_400_000

const dateOf = (announcement: Announcement) => announcement.published_at ?? announcement.created_at

function byMonth(announcements: Announcement[]) {
  const months = new Map<string, Announcement[]>()
  for (const announcement of [...announcements].sort((a, b) => dateOf(b).localeCompare(dateOf(a)))) {
    const month = formatMonthYear(dateOf(announcement))
    months.set(month, [...(months.get(month) ?? []), announcement])
  }
  return [...months]
}

function Pinned({ announcement }: { announcement: Announcement }) {
  return (
    <Link to={`/annonces/${announcement.announcement_id}`} data-ripple="" className="group flex flex-col overflow-hidden rounded-3xl bg-ink text-white">
      {announcement.cover_image_url && (
        <div className="aspect-[16/9] overflow-hidden">
          <div className="size-full transition-transform duration-700 ease-out-expo group-hover:scale-[1.04]">
            <Cover src={announcement.cover_image_url} title={announcement.title} />
          </div>
        </div>
      )}
      <div className="flex flex-col gap-3 p-6">
        <p className="flex items-center gap-2 text-sm font-medium text-accent">
          <Pin className="size-4" /> À la une
        </p>
        <h2 className="text-2xl leading-tight text-white">{announcement.title}</h2>
        <p className="text-sm text-white/75">{excerpt(announcement.content, 180)}</p>
        <p className="mt-2 flex items-center justify-between gap-3 text-sm">
          <span className="text-white/55">{formatDate(dateOf(announcement))}</span>
          <span className="inline-flex items-center gap-1.5 font-semibold text-accent">
            Lire <ArrowRight className="size-4 transition-transform duration-300 ease-out-expo group-hover:translate-x-1" />
          </span>
        </p>
      </div>
    </Link>
  )
}

export default function Annonces() {
  usePageMeta("Annonces — Griote Project", "Les nouvelles, appels et événements de Griote Project.")
  const { data: announcements = [], isLoading } = useAnnouncements()
  const [now] = useState(() => Date.now())
  const pinned = announcements.filter((item) => item.is_featured)
  const months = byMonth(announcements.filter((item) => !item.is_featured))

  return (
    <>
      <PageHeader site="news" />
      <div className="mx-auto max-w-7xl px-5 py-6 sm:px-8 sm:py-10">
        {isLoading && <AnnouncementListSkeleton />}

        <div className="grid items-start gap-10 lg:grid-cols-[minmax(0,1fr)_23rem] lg:gap-12">
          {pinned.length > 0 && (
            <aside aria-label="À la une" className="flex flex-col gap-4 lg:sticky lg:top-24 lg:order-last">
              {pinned.map((announcement) => (
                <Reveal key={announcement.announcement_id}>
                  <Pinned announcement={announcement} />
                </Reveal>
              ))}
            </aside>
          )}

          <div className="flex flex-col gap-10">
            {months.map(([month, items]) => (
              <section key={month} aria-label={month}>
                <h2 className="mb-4 flex items-center gap-4 font-sans text-sm font-semibold tracking-[0.14em] text-muted-foreground uppercase">
                  {month}
                  <span className="h-px flex-1 bg-border" />
                </h2>
                <Stagger className="flex flex-col gap-3">
                  {items.map((announcement) => (
                    <StaggerItem key={announcement.announcement_id}>
                      <AnnouncementCard announcement={announcement} isNew={now - Date.parse(dateOf(announcement)) < WEEK} />
                    </StaggerItem>
                  ))}
                </Stagger>
              </section>
            ))}
          </div>
        </div>

        {!isLoading && announcements.length === 0 && <EmptyState title="Aucune annonce pour le moment" />}
      </div>
    </>
  )
}
