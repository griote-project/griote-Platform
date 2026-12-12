import type { ReactNode } from "react"

import { cn } from "@/lib/utils"

/** A phone, drawn in CSS around whatever screen it is given. */
export function PhoneFrame({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <div className={cn("relative mx-auto aspect-[9/19] w-[15.5rem] rounded-[2.4rem] bg-ink p-[0.55rem] shadow-[0_40px_80px_-30px_rgba(17,19,24,0.6)]", className)}>
      <div className="relative size-full overflow-hidden rounded-[1.9rem] bg-white">
        <span aria-hidden className="absolute top-2 left-1/2 z-10 h-5 w-20 -translate-x-1/2 rounded-full bg-ink" />
        {children}
      </div>
    </div>
  )
}

/** A browser window, with its three dots and address bar. */
export function BrowserFrame({ children, url = "griote-project.lescracks.com", className }: { children: ReactNode; url?: string; className?: string }) {
  return (
    <div className={cn("overflow-hidden rounded-2xl border border-border bg-white text-foreground shadow-[0_40px_80px_-40px_rgba(17,19,24,0.45)]", className)}>
      <div className="flex items-center gap-3 border-b border-border bg-secondary/70 px-4 py-3">
        <span className="flex gap-1.5">
          <i className="size-2.5 rounded-full bg-[#e8a598]" />
          <i className="size-2.5 rounded-full bg-[#ecd08a]" />
          <i className="size-2.5 rounded-full bg-[#a9d3a3]" />
        </span>
        <span className="flex-1 truncate rounded-md bg-white px-3 py-1 text-center text-xs text-muted-foreground">{url}</span>
      </div>
      {children}
    </div>
  )
}

/** What a reader sees on a thesis page, reduced to its shapes. */
export function ThesisScreen() {
  return (
    <div className="flex h-full flex-col gap-3 p-4 pt-9">
      <div className="h-24 rounded-xl bg-accent/90" />
      <div className="h-3 w-3/4 rounded-full bg-ink" />
      <div className="h-3 w-1/2 rounded-full bg-ink" />
      <div className="mt-1 flex gap-1.5">
        <span className="h-5 w-14 rounded-full bg-secondary" />
        <span className="h-5 w-16 rounded-full bg-secondary" />
      </div>
      <div className="mt-2 space-y-2">
        <div className="h-2 rounded-full bg-border" />
        <div className="h-2 rounded-full bg-border" />
        <div className="h-2 w-5/6 rounded-full bg-border" />
        <div className="h-2 w-2/3 rounded-full bg-border" />
      </div>
      <div className="mt-auto h-11 rounded-xl bg-ink" />
    </div>
  )
}

/** The reviewer's checklist, as the project's team sees it. */
export function ReviewScreen() {
  const rows = [
    { label: "Identité vérifiée", done: true },
    { label: "Inscription confirmée", done: true },
    { label: "Authenticité du travail", done: false },
  ]
  return (
    <div className="grid gap-0 sm:grid-cols-[1fr_1.1fr]">
      <div className="hidden bg-secondary/60 p-5 sm:block">
        <div className="mb-4 h-3 w-24 rounded-full bg-ink/80" />
        {[0, 1, 2, 3].map((i) => (
          <div key={i} className={cn("mb-2 flex items-center gap-3 rounded-lg p-2.5", i === 1 && "bg-white shadow-sm")}>
            <span className="size-8 rounded-md bg-accent/80" />
            <span className="flex-1 space-y-1.5">
              <i className="block h-2 w-4/5 rounded-full bg-ink/70" />
              <i className="block h-2 w-1/2 rounded-full bg-border" />
            </span>
          </div>
        ))}
      </div>
      <div className="p-5">
        <p className="text-sm font-semibold">Vérification</p>
        <ul className="mt-4 space-y-2.5">
          {rows.map((row) => (
            <li key={row.label} className="flex items-center gap-3 rounded-xl border border-border p-3 text-sm">
              <span className={cn("grid size-5 place-items-center rounded-full text-[0.65rem] text-white", row.done ? "bg-success" : "border border-input bg-white")}>{row.done && "✓"}</span>
              {row.label}
            </li>
          ))}
        </ul>
        <div className="mt-5 flex gap-2">
          <span className="h-10 flex-1 rounded-lg bg-secondary" />
          <span className="h-10 flex-1 rounded-lg bg-ink" />
        </div>
      </div>
    </div>
  )
}
