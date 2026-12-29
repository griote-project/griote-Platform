import { Skeleton } from "@/components/ui/skeleton"

/** The shape of a page of the public site: its band, a title, then rows of cards. Shown while the code of the page arrives. */
export function PageSkeleton() {
  return (
    <div role="status" aria-label="Chargement de la page">
      <Skeleton className="h-52 rounded-none sm:h-64" />
      <div className="mx-auto max-w-7xl px-5 py-8 sm:px-8">
        <Skeleton className="mb-6 h-4 w-40" />
        <CardGridSkeleton count={8} />
      </div>
    </div>
  )
}

/** One card of a list of theses, as tall as the real one so that nothing jumps when it arrives. */
export function CardSkeleton() {
  return (
    <div className="flex h-full gap-4 rounded-2xl border border-border p-4">
      <Skeleton className="aspect-[3/4] w-24 shrink-0 rounded-lg sm:w-28" />
      <div className="flex flex-1 flex-col gap-3">
        <Skeleton className="h-5 w-11/12" />
        <Skeleton className="h-5 w-3/5" />
        <Skeleton className="mt-1 h-4 w-1/2" />
        <Skeleton className="h-4 w-2/3" />
      </div>
    </div>
  )
}

export function CardGridSkeleton({ count = 8 }: { count?: number }) {
  return (
    <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
      {Array.from({ length: count }, (_, index) => (
        <CardSkeleton key={index} />
      ))}
    </div>
  )
}
