import type { ReactNode } from "react"
import { Area, AreaChart, ResponsiveContainer, Tooltip } from "recharts"
import { m } from "motion/react"

import { AdminCard } from "@/components/admin/AdminComponents"
import { EASE } from "@/components/motion/primitives"
import { cn } from "@/lib/utils"
import { C, number } from "@/components/admin/chartTheme"

interface PanelProps {
  title: string
  description?: string
  children: ReactNode
  extra?: ReactNode
  className?: string
}

export function Panel({ title, description, children, extra, className }: PanelProps) {
  return (
    <AdminCard title={title} description={description} action={extra} className={className}>
      {children}
    </AdminCard>
  )
}

export function EmptyState({ message = "Aucune donnée sur la période" }: { message?: string }) {
  return <p className="py-8 text-center text-sm text-muted-foreground">{message}</p>
}

export function ChartSkeleton({ height = 220 }: { height?: number }) {
  // The height is a prop of the chart it stands for.
  return <div className="w-full animate-pulse rounded-xl bg-secondary" style={{ height }} />
}

interface SparklineProps {
  data: { count: number }[]
  color?: string
}

/** The shape of a series, without axes: enough to tell whether it climbs. */
export function Sparkline({ data, color = C.accent }: SparklineProps) {
  if (data.length < 2) return null
  return (
    <div className="h-10 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <AreaChart data={data} margin={{ top: 4, right: 0, bottom: 0, left: 0 }}>
          <defs>
            <linearGradient id={`spark-${color.slice(1)}`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor={color} stopOpacity={0.28} />
              <stop offset="100%" stopColor={color} stopOpacity={0} />
            </linearGradient>
          </defs>
          <Area type="monotone" dataKey="count" stroke={color} strokeWidth={2} fill={`url(#spark-${color.slice(1)})`} isAnimationActive />
          <Tooltip content={() => null} />
        </AreaChart>
      </ResponsiveContainer>
    </div>
  )
}

interface RankedRow {
  id: string
  label: ReactNode
  hint?: string
  value: number
  /** Printed instead of the raw value, for a share or a unit. */
  display?: string
}

/** A ranking as bars: the length says it before the number does. */
export function Ranked({ rows, tone = "accent" }: { rows: RankedRow[]; tone?: "accent" | "ink" }) {
  const max = Math.max(...rows.map((row) => row.value), 1)
  return (
    <ol className="space-y-3.5">
      {rows.map((row, index) => (
        <li key={row.id}>
          <div className="flex items-baseline justify-between gap-3">
            <p className="min-w-0 truncate text-sm font-medium">{row.label}</p>
            <span className="shrink-0 text-sm font-semibold tabular-nums">{row.display ?? number(row.value)}</span>
          </div>
          <div className="mt-1.5 h-1.5 overflow-hidden rounded-full bg-secondary">
            <m.div
              className={cn("h-full origin-left rounded-full", tone === "accent" ? "bg-accent" : "bg-ink")}
              style={{ width: "100%" }}
              initial={{ scaleX: 0 }}
              animate={{ scaleX: row.value / max }}
              transition={{ duration: 0.9, ease: EASE, delay: index * 0.05 }}
            />
          </div>
          {row.hint && <p className="mt-1 text-xs text-muted-foreground">{row.hint}</p>}
        </li>
      ))}
    </ol>
  )
}

interface InsightProps {
  icon: ReactNode
  children: ReactNode
}

/** One sentence that says what a decision maker would otherwise read in three charts. */
export function Insight({ icon, children }: InsightProps) {
  return (
    <li className="flex gap-3">
      <span className="grid size-9 shrink-0 place-items-center rounded-full bg-gold-soft text-accent [&_svg]:size-[1.1rem]">{icon}</span>
      <p className="text-[0.95rem] leading-snug text-foreground/90">{children}</p>
    </li>
  )
}
