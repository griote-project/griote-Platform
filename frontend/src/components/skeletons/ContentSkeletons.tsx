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

/** The lead article of the blog: a wide picture, then its words. */
export function LeadArticleSkeleton() {
  return (
    <div className="flex flex-col gap-4">
      <Skeleton className="aspect-[16/9] rounded-3xl lg:aspect-[2/1]" />
      <Skeleton className="h-4 w-24" />
      <Skeleton className="h-9 w-11/12" />
      <Skeleton className="h-4 w-2/3" />
    </div>
  )
}

/** The lines of the blog: words on the left, a small picture on the right. */
export function ArticleRowsSkeleton({ count = 4 }: { count?: number }) {
  return (
    <div role="status" aria-label="Chargement des articles" className="mt-6 divide-y divide-border border-t border-border">
      {Array.from({ length: count }, (_, index) => (
        <div key={index} className="flex gap-4 py-5 sm:gap-7">
          <div className="flex min-w-0 flex-1 flex-col gap-3">
            <Skeleton className="h-3.5 w-24" />
            <Skeleton className="h-6 w-11/12" />
            <Skeleton className="h-4 w-2/5" />
          </div>
          <Skeleton className="size-24 shrink-0 rounded-xl sm:h-32 sm:w-48" />
        </div>
      ))}
    </div>
  )
}

/** The notice board: a date and two lines, repeated. */
export function AnnouncementListSkeleton({ count = 4 }: { count?: number }) {
  return (
    <div role="status" aria-label="Chargement des annonces" className="flex flex-col gap-3">
      {Array.from({ length: count }, (_, index) => (
        <div key={index} className="flex gap-4 rounded-2xl border border-border p-4 sm:gap-5 sm:p-5">
          <Skeleton className="h-16 w-14 shrink-0 rounded-xl sm:w-16" />
          <div className="flex min-w-0 flex-1 flex-col justify-center gap-2.5">
            <Skeleton className="h-5 w-3/5" />
            <Skeleton className="h-4 w-11/12" />
          </div>
        </div>
      ))}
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
