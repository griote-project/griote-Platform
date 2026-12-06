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
export function CardSkeleton({ aspect = "aspect-[3/4]" }: { aspect?: string }) {
  return (
    <div className="flex flex-col gap-3">
      <Skeleton className={`${aspect} rounded-lg`} />
      <Skeleton className="h-4 w-4/5" />
      <Skeleton className="h-3 w-2/5" />
    </div>
  )
}

export function CardGridSkeleton({ count = 8 }: { count?: number }) {
  return (
    <div className="grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 sm:gap-x-6 xl:grid-cols-4">
      {Array.from({ length: count }, (_, index) => (
        <CardSkeleton key={index} />
      ))}
    </div>
  )
}
