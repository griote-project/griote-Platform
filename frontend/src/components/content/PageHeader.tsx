import type { ReactNode } from "react"
import { m } from "motion/react"

import { EASE, SplitWords } from "@/components/motion/primitives"
import { EditBadge } from "@/components/site/editable"
import { editable } from "@/lib/site/editable"
import { SitePhoto } from "@/components/site/SitePhoto"
import { readAccent } from "@/lib/site/accent"
import { useSite } from "@/lib/site/content"
import { cn } from "@/lib/utils"

interface PageHeaderProps {
  /** The page whose title, description and picture the team writes: "depots", "articles"… */
  site: "depots" | "publications" | "articles" | "news" | "board"
  /** Controls that sit on the same line as the title: a search field, a set of filters. */
  children?: ReactNode
  className?: string
}

/** A low photographic band that runs under the floating menu: the title and its controls share one line, so the content starts high. */
export function PageHeader({ site, children, className }: PageHeaderProps) {
  const t = useSite()
  const title = readAccent(t(`${site}.title`))
  const description = t(`${site}.description`)
  return (
    <header className="relative isolate overflow-hidden bg-ink text-white">
      <SitePhoto field={`${site}.photo`} dark className="absolute inset-0 -z-10 opacity-60" />
      <div className="absolute inset-0 -z-10 bg-gradient-to-r from-ink/90 via-ink/65 to-ink/35" />
      <div className="pointer-events-none absolute inset-x-0 top-0 -z-10 h-32 bg-gradient-to-b from-ink/75 to-transparent" />
      <EditBadge field={`${site}.photo`} className="top-[4.25rem] bottom-auto sm:top-24" />
      <div className={cn("mx-auto flex max-w-7xl flex-col gap-4 px-5 pt-[4.75rem] pb-5 sm:px-8 lg:flex-row lg:items-end lg:justify-between lg:gap-10 lg:pt-[5.75rem] lg:pb-6", className)}>
        <div className="min-w-0">
          <div {...editable(`${site}.title`)}>
            <SplitWords text={title.text} emphasis={title.emphasis} as="h1" className="text-[1.9rem] leading-none text-white sm:text-[2.6rem]" />
          </div>
          {description && (
            <m.p {...editable(`${site}.description`)} className="mt-2 hidden max-w-xl text-white/75 sm:block" initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.7, ease: EASE, delay: 0.25 }}>
              {description}
            </m.p>
          )}
        </div>
        {children && <div className="w-full lg:w-auto">{children}</div>}
      </div>
    </header>
  )
}
