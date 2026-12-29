import { useQuery } from "@tanstack/react-query"

import { useAuth } from "@/auth/useAuth"
import { getDepotById } from "@/services/depot.service"

/**
 * A work by what its address says, and whether this person may save its files. Kept a minute: each request
 * counts as a view, and going from the page to the reader is one visit.
 */
export function useDepot(ref: string, enabled = true) {
  const { user } = useAuth()
  const query = useQuery({ queryKey: ["depot", ref], queryFn: () => getDepotById(ref), enabled, staleTime: 60_000 })
  const depot = query.data
  const own = !!user && !!depot && (user.role === "ADMIN" || String(user.user_id) === String(depot.owner_id))
  return { ...query, depot, savable: own || depot?.downloadable !== false }
}
