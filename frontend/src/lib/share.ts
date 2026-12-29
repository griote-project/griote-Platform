import api from "@/lib/axios"
import type { Depot } from "@/services/admin.service"

/** The page of a work, by the words of its title; by its number when the title gives none. */
export function depotPath(depot: { depot_id: string | number; slug?: string }): string {
  const words = depot.slug && !/^\d+$/.test(depot.slug) ? depot.slug : depot.depot_id
  return `/depots/${words}`
}

/** The picture the networks show under the link of a work: the date changes with the work, so an old one is never shown. */
export function sharePicture(depot: Pick<Depot, "depot_id" | "updated_at">): string {
  return api.getUri({ url: `/seo/depots/${depot.depot_id}/image`, params: { v: Math.floor(Date.parse(depot.updated_at) / 1000) } })
}

export interface ShareTarget {
  name: string
  href: string
}

/** Where a link can be sent; each network draws the preview itself from the page. */
export function shareTargets(title: string, url: string): ShareTarget[] {
  const link = encodeURIComponent(url)
  const text = encodeURIComponent(title)
  return [
    { name: "WhatsApp", href: `https://wa.me/?text=${text}%0A${link}` },
    { name: "Facebook", href: `https://www.facebook.com/sharer/sharer.php?u=${link}` },
    { name: "LinkedIn", href: `https://www.linkedin.com/sharing/share-offsite/?url=${link}` },
    { name: "X", href: `https://twitter.com/intent/tweet?text=${text}&url=${link}` },
    { name: "Telegram", href: `https://t.me/share/url?url=${link}&text=${text}` },
    { name: "E-mail", href: `mailto:?subject=${text}&body=${link}` },
  ]
}
