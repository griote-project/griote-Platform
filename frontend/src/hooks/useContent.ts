import { useQuery } from "@tanstack/react-query"

import { getPublishedAnnouncements } from "@/services/announcement.service"
import { getArticles } from "@/services/article.service"
import { getCategories } from "@/services/category.service"
import { getPublicDepots } from "@/services/depot.service"
import { getInstitutions } from "@/services/institution.service"
import { getTags } from "@/services/tag.service"

const fiveMinutes = 5 * 60 * 1000

export type DepotKind = "THESIS" | "PUBLICATION"

/** Theses and publications share one list on the server: each page keeps the kind it shows. */
export const usePublishedDepots = (kind: DepotKind = "THESIS") =>
  useQuery({
    queryKey: ["depots", "published"],
    queryFn: getPublicDepots,
    staleTime: fiveMinutes,
    select: (depots) => depots.filter((depot) => (depot.kind ?? "THESIS") === kind),
  })

export const usePublishedArticles = () =>
  useQuery({ queryKey: ["articles", "published"], queryFn: () => getArticles({ status: "PUBLISHED" }), staleTime: fiveMinutes })

export const useAnnouncements = () =>
  useQuery({ queryKey: ["announcements", "published"], queryFn: getPublishedAnnouncements, staleTime: fiveMinutes })

export const useCategories = () => useQuery({ queryKey: ["categories"], queryFn: getCategories, staleTime: fiveMinutes })

export const useTags = () => useQuery({ queryKey: ["tags"], queryFn: getTags, staleTime: fiveMinutes })

export const useInstitutions = () => useQuery({ queryKey: ["institutions"], queryFn: getInstitutions, staleTime: fiveMinutes })
