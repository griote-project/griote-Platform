import type { ReactNode } from "react"
import { Link } from "react-router-dom"
import { m } from "motion/react"

import { StatusBadge } from "@/components/brand/StatusBadge"
import { ArrowLeft, Search, TrendingDown, TrendingUp } from "@/components/icons"
import { Photo } from "@/components/media/Photo"
import { EASE } from "@/components/motion/primitives"
import { initials } from "@/lib/assets"
import { cn } from "@/lib/utils"

export { StatusBadge }

interface AdminPageHeaderProps {
  title: string
  description?: string
  action?: ReactNode
  /** A slot of assets/photos for the band behind the title. */
  photo?: string
  /** A link to the list this screen belongs to, shown above the title. */
  back?: { to: string; label: string }
  className?: string
}

/** A low photographic band: the title and its main action share one line so the data starts right under it. */
export function AdminPageHeader({ title, description, action, photo = "campus", back, className }: AdminPageHeaderProps) {
  return (
    <m.header
      initial={{ opacity: 0, y: 10 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.6, ease: EASE }}
      className={cn("relative isolate mb-4 overflow-hidden rounded-2xl bg-ink text-white", className)}
    >
      <Photo slot={photo} dark className="absolute inset-0 -z-10 opacity-60" />
      <div className="absolute inset-0 -z-10 bg-gradient-to-r from-ink/95 via-ink/70 to-ink/30" />
      <div className="flex flex-col gap-3 px-5 py-4 sm:flex-row sm:items-center sm:justify-between sm:px-7 sm:py-5">
        <div className="min-w-0">
          {back && (
            <Link to={back.to} className="mb-1 inline-flex items-center gap-1 text-sm text-white/70 transition-colors hover:text-white">
              <ArrowLeft className="size-3.5" /> {back.label}
            </Link>
          )}
          <h1 className="line-clamp-2 text-[1.45rem] leading-tight text-white sm:text-[1.7rem]">{title}</h1>
          {description && <p className="mt-0.5 line-clamp-1 text-sm text-white/70">{description}</p>}
        </div>
        {action && <div className="flex shrink-0 flex-wrap items-center gap-2">{action}</div>}
      </div>
    </m.header>
  )
}

interface AdminStatsCardProps {
  title: string
  value: string | number
  description?: string
  icon: ReactNode
  trend?: { value: number; isPositive: boolean }
  onClick?: () => void
  active?: boolean
}

/** A figure of the dashboard: the number is the largest thing on the card. */
export function AdminStatsCard({ title, value, description, icon, trend, onClick, active }: AdminStatsCardProps) {
  const Tag = onClick ? "button" : "div"
  return (
    <Tag
      onClick={onClick}
      className={cn(
        "group relative flex w-full items-center gap-3 overflow-hidden rounded-2xl border bg-card p-3.5 text-left sm:gap-4 transition-[transform,border-color,box-shadow] duration-300 ease-out-expo sm:p-5",
        active ? "border-ink" : "border-transparent",
        onClick && "cursor-pointer hover:-translate-y-0.5 hover:shadow-[0_16px_32px_-22px_rgba(17,19,24,0.5)] active:scale-[0.99]",
      )}
    >
      <span className="grid size-9 shrink-0 place-items-center rounded-full bg-gold-soft text-accent transition-colors group-hover:bg-accent group-hover:text-white sm:size-11 [&_svg]:size-[1.1rem] sm:[&_svg]:size-5">{icon}</span>
      <div className="min-w-0 flex-1">
        <p className="line-clamp-2 text-[0.82rem] leading-tight text-muted-foreground sm:text-sm">{title}</p>
        <p className="truncate text-[1.9rem] leading-none font-semibold tracking-[-0.03em] tabular-nums">{value}</p>
        {(description || trend) && (
          <p className="mt-1.5 flex items-center gap-1.5 text-xs text-muted-foreground">
            {trend && (
              <span className={cn("inline-flex items-center gap-0.5 font-semibold", trend.isPositive ? "text-success" : "text-destructive")}>
                {trend.isPositive ? <TrendingUp className="size-3.5" /> : <TrendingDown className="size-3.5" />}
                {Math.abs(trend.value)}%
              </span>
            )}
            {description}
          </p>
        )}
      </div>
    </Tag>
  )
}

interface AdminCardProps {
  title?: string
  description?: string
  children: ReactNode
  className?: string
  action?: ReactNode
  noPadding?: boolean
}

export function AdminCard({ title, description, children, className, action, noPadding }: AdminCardProps) {
  return (
    <section className={cn("flex flex-col overflow-hidden rounded-2xl bg-card", className)}>
      {(title || action) && (
        <div className="flex items-center justify-between gap-3 px-5 pt-4 sm:px-6 sm:pt-5">
          <div className="min-w-0">
            {title && <h2 className="font-sans text-[1.02rem] font-semibold tracking-normal">{title}</h2>}
            {description && <p className="text-sm text-muted-foreground">{description}</p>}
          </div>
          {action && <div className="shrink-0">{action}</div>}
        </div>
      )}
      <div className={cn("flex-1", !noPadding && "p-5 sm:p-6")}>{children}</div>
    </section>
  )
}

interface AdminEmptyStateProps {
  title: string
  description?: string
  icon?: ReactNode
  action?: ReactNode
}

export function AdminEmptyState({ title, description, icon, action }: AdminEmptyStateProps) {
  return (
    <div className="flex flex-col items-center justify-center gap-3 py-14 text-center">
      {icon && <span className="grid size-14 place-items-center rounded-full bg-gold-soft text-accent [&_svg]:size-6">{icon}</span>}
      <h3 className="text-display text-xl">{title}</h3>
      {description && <p className="max-w-sm text-sm text-muted-foreground">{description}</p>}
      {action}
    </div>
  )
}

interface AdminTabItem {
  key: string
  label: string
  count?: number
  icon?: ReactNode
}

interface AdminTabsProps {
  tabs: AdminTabItem[]
  value: string
  onChange: (key: string) => void
  /** Distinguishes the sliding underline of two tab bars on the same screen. */
  id: string
  className?: string
}

/** Tabs with an underline that slides to the selected one. */
export function AdminTabs({ tabs, value, onChange, id, className }: AdminTabsProps) {
  return (
    <div role="tablist" className={cn("scrollbar-none flex gap-1 overflow-x-auto", className)}>
      {tabs.map((tab) => {
        const selected = tab.key === value
        return (
          <button
            key={tab.key}
            role="tab"
            aria-selected={selected}
            onClick={() => onChange(tab.key)}
            className={cn(
              "relative flex h-11 shrink-0 items-center gap-2 px-3.5 text-[0.92rem] font-medium whitespace-nowrap transition-colors [&_svg]:size-[1.05rem]",
              selected ? "text-ink" : "text-muted-foreground hover:text-ink",
            )}
          >
            {tab.icon}
            {tab.label}
            {tab.count !== undefined && (
              <span className={cn("rounded-full px-1.5 text-xs tabular-nums transition-colors", selected ? "bg-accent text-white" : "bg-secondary text-muted-foreground")}>{tab.count}</span>
            )}
            {selected && <m.span layoutId={`admin-tabs-${id}`} className="absolute inset-x-2 bottom-0 h-0.5 rounded-full bg-accent" transition={{ type: "spring", stiffness: 500, damping: 40 }} />}
          </button>
        )
      })}
    </div>
  )
}

interface SegmentedProps<T extends string> {
  options: readonly T[]
  value: T
  onChange: (value: T) => void
  id: string
  /** "dark" for a control that sits on a photo band. */
  tone?: "light" | "dark"
}

/** A small set of exclusive choices, the selected one carried by a pill that slides. */
export function Segmented<T extends string>({ options, value, onChange, id, tone = "light" }: SegmentedProps<T>) {
  const dark = tone === "dark"
  return (
    <div className={cn("inline-flex gap-0.5 rounded-full p-1", dark ? "bg-white/15" : "bg-secondary")}>
      {options.map((option) => (
        <button
          key={option}
          onClick={() => onChange(option)}
          className={cn(
            "relative h-8 rounded-full px-4 text-sm font-medium transition-colors",
            option === value ? "text-ink" : dark ? "text-white/75 hover:text-white" : "text-muted-foreground hover:text-ink",
          )}
        >
          {option === value && <m.span layoutId={`segmented-${id}`} className="absolute inset-0 rounded-full bg-white shadow-sm" transition={{ type: "spring", stiffness: 500, damping: 40 }} />}
          <span className="relative">{option}</span>
        </button>
      ))}
    </div>
  )
}

interface TableProps {
  children: ReactNode
  className?: string
}

export function AdminTable({ children, className }: TableProps) {
  return (
    <div className={cn("overflow-hidden rounded-2xl bg-card", className)}>
      <div className="overflow-x-auto">
        <table className="w-full">{children}</table>
      </div>
    </div>
  )
}

export function AdminTableHeader({ children }: { children: ReactNode }) {
  return <thead className="border-b border-border">{children}</thead>
}

export function AdminTableBody({ children }: { children: ReactNode }) {
  return <tbody className="divide-y divide-border/70">{children}</tbody>
}

export function AdminTableRow({ children, className }: TableProps) {
  return <tr className={cn("transition-colors hover:bg-secondary/60", className)}>{children}</tr>
}

export function AdminTableHead({ children, className }: TableProps) {
  return <th className={cn("px-3 py-3 text-left text-xs font-medium sm:px-4 whitespace-nowrap text-muted-foreground", className)}>{children}</th>
}

export function AdminTableCell({ children, className }: TableProps) {
  return <td className={cn("px-3 py-3 text-sm sm:px-4", className)}>{children}</td>
}

interface ActionButtonProps {
  icon: ReactNode
  title: string
  onClick: () => void
  variant?: "default" | "danger" | "success" | "warning" | "info"
  disabled?: boolean
}

const actionStyles = {
  default: "text-muted-foreground hover:bg-secondary hover:text-foreground",
  danger: "text-destructive hover:bg-destructive/10",
  success: "text-success hover:bg-success/10",
  warning: "text-warning hover:bg-warning/10",
  info: "text-accent hover:bg-gold-soft",
} as const

export function ActionButton({ icon, title, onClick, variant = "default", disabled }: ActionButtonProps) {
  return (
    <button
      onClick={onClick}
      disabled={disabled}
      title={title}
      aria-label={title}
      className={cn("grid size-8 place-items-center rounded-full transition-[background-color,color,transform] sm:size-9 duration-150 active:scale-90 disabled:cursor-not-allowed disabled:opacity-40 [&_svg]:size-[1.1rem]", actionStyles[variant])}
    >
      {icon}
    </button>
  )
}

interface GoldButtonProps {
  children: ReactNode
  onClick?: () => void
  disabled?: boolean
  type?: "button" | "submit"
  size?: "sm" | "md"
  className?: string
  icon?: ReactNode
}

/** The main action of a screen, in the accent colour. */
export function GoldButton({ children, onClick, disabled, type = "button", size = "md", className, icon }: GoldButtonProps) {
  return (
    <button
      type={type}
      onClick={onClick}
      disabled={disabled}
      className={cn(
        "inline-flex items-center justify-center gap-2 rounded-full bg-accent font-semibold text-accent-foreground transition-[transform,background-color] duration-200 hover:bg-gold-deep active:scale-[0.97] disabled:pointer-events-none disabled:opacity-50 [&_svg]:size-[1.05rem]",
        size === "md" ? "h-10 px-5 text-[0.92rem]" : "h-8 px-3.5 text-[0.84rem]",
        className,
      )}
    >
      {icon}
      {children}
    </button>
  )
}

interface SearchInputProps {
  value: string
  onChange: (value: string) => void
  placeholder?: string
  className?: string
}

export function SearchInput({ value, onChange, placeholder = "Rechercher…", className }: SearchInputProps) {
  return (
    <label className={cn("relative block", className)}>
      <Search className="pointer-events-none absolute top-1/2 left-4 size-[1.1rem] -translate-y-1/2 text-muted-foreground" />
      <input
        type="search"
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        aria-label={placeholder}
        className="h-11 w-full rounded-full border border-transparent bg-secondary pr-4 pl-11 text-base outline-none transition-[border-color,background-color] placeholder:text-muted-foreground/80 focus-visible:border-ink focus-visible:bg-white md:text-[0.95rem]"
      />
    </label>
  )
}

const avatarColors = ["bg-ink", "bg-accent", "bg-gold-deep", "bg-success", "bg-muted-foreground"]

interface UserAvatarProps {
  firstName: string
  lastName: string
  size?: "sm" | "md" | "lg"
}

const avatarSizes = { sm: "size-8 text-xs", md: "size-10 text-sm", lg: "size-14 text-lg" } as const

export function UserAvatar({ firstName, lastName, size = "sm" }: UserAvatarProps) {
  const color = avatarColors[((firstName.charCodeAt(0) || 0) + (lastName.charCodeAt(0) || 0)) % avatarColors.length]
  return <span className={cn("grid shrink-0 place-items-center rounded-full font-semibold text-white", color, avatarSizes[size])}>{initials(firstName, lastName)}</span>
}
