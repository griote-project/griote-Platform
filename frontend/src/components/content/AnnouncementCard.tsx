import { Link } from "react-router-dom"

import { NavArrowRight } from "@/components/icons"
import { dayOfMonth, excerpt, shortMonth } from "@/lib/format"
import type { Announcement } from "@/types/announcement"

import { Cover } from "./Cover"

interface AnnouncementCardProps {
  announcement: Announcement
  isNew?: boolean
}

/** One line of the notice board: the day it was said, then what was said. */
export function AnnouncementCard({ announcement, isNew = false }: AnnouncementCardProps) {
  const date = announcement.published_at ?? announcement.created_at
  return (
    <Link
      to={`/annonces/${announcement.announcement_id}`}
      data-ripple=""
      className="group flex items-start gap-4 rounded-2xl border border-border bg-card p-4 transition-[border-color,box-shadow,transform] duration-300 ease-out-expo hover:-translate-y-0.5 hover:border-ink/30 hover:shadow-[0_18px_36px_-24px_rgba(17,19,24,0.4)] sm:gap-5 sm:p-5"
    >
      <time dateTime={date} className="flex w-14 shrink-0 flex-col items-center rounded-xl bg-secondary py-2.5 transition-colors group-hover:bg-ink group-hover:text-white sm:w-16">
        <span className="text-2xl leading-none font-semibold tracking-tight">{dayOfMonth(date)}</span>
        <span className="mt-1 text-xs font-medium uppercase opacity-60">{shortMonth(date)}</span>
      </time>
      <div className="min-w-0 flex-1">
        <h3 className="line-clamp-2 text-lg leading-snug transition-colors group-hover:text-accent sm:text-xl">
          {isNew && <span role="img" aria-label="Nouveau" className="mr-2 inline-block size-2 rounded-full bg-accent align-middle" />}
          {announcement.title}
        </h3>
        <p className="mt-1.5 line-clamp-2 text-sm text-muted-foreground">{excerpt(announcement.content, 150)}</p>
      </div>
      {announcement.cover_image_url && (
        <div className="hidden size-20 shrink-0 overflow-hidden rounded-xl sm:block">
          <Cover src={announcement.cover_image_url} title={announcement.title} />
        </div>
      )}
      <NavArrowRight className="mt-1 size-5 shrink-0 text-muted-foreground transition-transform duration-300 ease-out-expo group-hover:translate-x-1" />
    </Link>
  )
}
