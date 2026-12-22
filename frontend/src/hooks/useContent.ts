import { useQuery } from "@tanstack/react-query"

import { getPublishedAnnouncements } from "@/services/announcement.service"
import { getArticles } from "@/services/article.service"
import { getCategories } from "@/services/category.service"
import { getPublicDepots } from "@/services/depot.service"
import { getInstitutions } from "@/services/institution.service"
import { getTags } from "@/services/tag.service"

const fiveMinutes = 5 * 60 * 1000

export const usePublishedDepots = () =>
  useQuery({ queryKey: ["depots", "published"], queryFn: getPublicDepots, staleTime: fiveMinutes })

export const usePublishedArticles = () =>
  useQuery({ queryKey: ["articles", "published"], queryFn: () => getArticles({ status: "PUBLISHED" }), staleTime: fiveMinutes })

export const useAnnouncements = () =>
  useQuery({ queryKey: ["announcements", "published"], queryFn: getPublishedAnnouncements, staleTime: fiveMinutes })

export const useCategories = () => useQuery({ queryKey: ["categories"], queryFn: getCategories, staleTime: fiveMinutes })

export const useTags = () => useQuery({ queryKey: ["tags"], queryFn: getTags, staleTime: fiveMinutes })

export const useInstitutions = () => useQuery({ queryKey: ["institutions"], queryFn: getInstitutions, staleTime: fiveMinutes })
