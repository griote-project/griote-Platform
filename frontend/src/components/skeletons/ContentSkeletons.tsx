import { Skeleton } from "@/components/ui/skeleton"

/** The article cards of the blog, with the height and the rhythm of the real ones. */
export function ArticleGridSkeleton({ count = 6 }: { count?: number }) {
  return (
    <div role="status" aria-label="Chargement des articles" className="grid gap-x-6 gap-y-10 sm:grid-cols-2 lg:grid-cols-3">
      {Array.from({ length: count }, (_, index) => (
        <div key={index} className="flex flex-col gap-4">
          <Skeleton className="aspect-[4/3] rounded-2xl" />
          <div className="flex flex-col gap-2.5">
            <Skeleton className="h-5 w-2/5 rounded-full" />
            <Skeleton className="h-6 w-11/12" />
            <Skeleton className="h-4 w-3/4" />
          </div>
        </div>
      ))}
    </div>
  )
}

/** The lead article of the blog: a wide picture and its text. */
export function LeadArticleSkeleton() {
  return (
    <div className="mb-10 grid overflow-hidden rounded-3xl bg-secondary lg:grid-cols-[1.35fr_1fr]">
      <Skeleton className="aspect-[16/9] rounded-none bg-border lg:aspect-auto lg:min-h-[19rem]" />
      <div className="flex flex-col justify-center gap-3 p-6 sm:p-8">
        <Skeleton className="h-5 w-24 rounded-full bg-border" />
        <Skeleton className="h-8 w-11/12 bg-border" />
        <Skeleton className="h-8 w-2/3 bg-border" />
        <Skeleton className="h-4 w-1/3 bg-border" />
      </div>
    </div>
  )
}

/** The announcements: one wide card, then the rows. */
export function AnnouncementListSkeleton({ count = 4 }: { count?: number }) {
  return (
    <div role="status" aria-label="Chargement des annonces">
      <Skeleton className="mb-6 h-56 rounded-3xl" />
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        {Array.from({ length: count }, (_, index) => (
          <div key={index} className="flex gap-5 rounded-2xl border border-border p-3">
            <Skeleton className="size-28 shrink-0 rounded-xl sm:size-32" />
            <div className="flex min-w-0 flex-1 flex-col justify-center gap-2.5">
              <Skeleton className="h-3.5 w-24" />
              <Skeleton className="h-5 w-11/12" />
              <Skeleton className="h-4 w-3/4" />
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}

/** A detail page: the dark band with its title, then the text. */
export function DetailSkeleton({ narrow = false }: { narrow?: boolean }) {
  return (
    <div role="status" aria-label="Chargement">
      <div className="bg-ink">
        <div className={`mx-auto px-5 pt-[4.75rem] pb-10 sm:px-8 lg:pt-[5.75rem] ${narrow ? "max-w-3xl" : "max-w-5xl"}`}>
          <Skeleton className="mb-8 h-4 w-24 bg-white/15" />
          <Skeleton className="mb-3 h-4 w-32 bg-white/15" />
          <Skeleton className="mb-3 h-10 w-11/12 bg-white/15 sm:h-12" />
          <Skeleton className="h-10 w-2/3 bg-white/15 sm:h-12" />
        </div>
      </div>
      <div className={`mx-auto flex flex-col gap-3 px-5 py-10 sm:px-8 sm:py-14 ${narrow ? "max-w-3xl" : "max-w-5xl"}`}>
        {[100, 96, 100, 88, 60].map((width, index) => (
          <Skeleton key={index} className="h-4" style={{ width: `${width}%` }} />
        ))}
        <Skeleton className="mt-4 h-4 w-full" />
        <Skeleton className="h-4 w-11/12" />
        <Skeleton className="h-4 w-2/5" />
      </div>
    </div>
  )
}

/** Rows of an admin table. */
export function TableSkeleton({ rows = 6, columns = 4 }: { rows?: number; columns?: number }) {
  return (
    <div role="status" aria-label="Chargement du tableau" className="flex flex-col divide-y divide-border">
      {Array.from({ length: rows }, (_, row) => (
        <div key={row} className="flex items-center gap-4 px-4 py-4">
          <Skeleton className="size-9 shrink-0 rounded-full" />
          <div className="grid flex-1 gap-4" style={{ gridTemplateColumns: `repeat(${columns}, minmax(0, 1fr))` }}>
            {Array.from({ length: columns }, (_, column) => (
              <Skeleton key={column} className={column === 0 ? "h-4 w-4/5" : "h-4 w-3/5"} />
            ))}
          </div>
        </div>
      ))}
    </div>
  )
}

/** A screen of the back office: its banner, then a panel of rows. Shown while the code of the screen arrives. */
export function AdminPageSkeleton() {
  return (
    <div role="status" aria-label="Chargement">
      <Skeleton className="mb-3 h-28 rounded-2xl" />
      <div className="rounded-2xl bg-card">
        <TableSkeleton rows={6} columns={3} />
      </div>
    </div>
  )
}
