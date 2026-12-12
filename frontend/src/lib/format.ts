const date = new Intl.DateTimeFormat("fr-FR", { day: "numeric", month: "long", year: "numeric" })
const monthYear = new Intl.DateTimeFormat("fr-FR", { month: "long", year: "numeric" })
const short = new Intl.DateTimeFormat("fr-FR", { day: "2-digit", month: "short" })

const dayNumber = new Intl.DateTimeFormat("fr-FR", { day: "numeric" })
const monthName = new Intl.DateTimeFormat("fr-FR", { month: "short" })

export const dayOfMonth = (value: string) => dayNumber.format(new Date(value))
export const shortMonth = (value: string) => monthName.format(new Date(value))

export const formatDate = (value?: string | null) => (value ? date.format(new Date(value)) : "")
export const formatMonthYear = (value?: string | null) => (value ? monthYear.format(new Date(value)) : "")
export const formatShortDate = (value?: string | null) => (value ? short.format(new Date(value)) : "")

export function formatSize(bytes?: number | null): string {
  if (!bytes) return ""
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} Ko`
  return `${(bytes / (1024 * 1024)).toFixed(1).replace(".", ",")} Mo`
}

export const levelLabel = (level?: string | null) => (level === "MASTER" ? "Master" : "")
export const institutionTypeLabel = (type?: string | null) =>
  type === "PUBLIC" ? "Établissement public" : type === "PRIVATE" ? "Établissement privé" : ""

export const fullName = (person?: { first_name?: string; last_name?: string } | null) =>
  person ? `${person.first_name ?? ""} ${person.last_name ?? ""}`.trim() : ""

/** First words of an HTML or plain text, for a card. */
export function excerpt(html: string | undefined, length = 160): string {
  const text = (html ?? "").replace(/<[^>]*>/g, " ").replace(/\s+/g, " ").trim()
  return text.length > length ? `${text.slice(0, length).trimEnd()}…` : text
}
