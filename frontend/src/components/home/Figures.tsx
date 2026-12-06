import { m } from "motion/react"
import { Link } from "react-router-dom"

import { ArrowRight } from "@/components/icons"
import { CountUp, EASE, Reveal } from "@/components/motion/primitives"
import { EditBadge } from "@/components/site/editable"
import { SitePhoto } from "@/components/site/SitePhoto"

interface FiguresProps {
  depots: number
  institutions: number
  domains: number
  articles: number
}

interface Row {
  value: number
  label: string
  to: string
}

/** The platform in figures: one band per figure, the number and its words at the same size across the full width. */
export function Figures({ depots, institutions, domains, articles }: FiguresProps) {
  const rows: Row[] = [
    { value: depots, label: "mémoires publiés", to: "/depots" },
    { value: institutions, label: "établissements", to: "/depots" },
    { value: domains, label: "domaines de recherche", to: "/depots" },
    { value: articles, label: "articles du blog", to: "/articles" },
  ]

  return (
    <section className="relative isolate overflow-hidden bg-ink text-white">
      <SitePhoto field="home.figures.photo" dark className="absolute inset-0 -z-10 opacity-50" />
      <div className="absolute inset-0 -z-10 bg-gradient-to-b from-ink via-ink/60 to-ink" />
      <EditBadge field="home.figures.photo" />
      <div className="mx-auto max-w-[96rem] px-5 py-16 sm:px-8 sm:py-24">
        {rows.map((row, index) => (
          <Reveal key={row.label} delay={index * 0.06} y={36}>
            <Link to={row.to} className="group relative flex items-center justify-between gap-6 py-6 sm:py-9">
              <m.span
                aria-hidden
                className="absolute inset-x-0 top-0 h-px origin-left bg-white/25"
                initial={{ scaleX: 0 }}
                whileInView={{ scaleX: 1 }}
                viewport={{ once: true }}
                transition={{ duration: 1.2, ease: EASE, delay: index * 0.06 }}
              />
              <p className="flex min-w-0 flex-wrap items-baseline gap-x-[0.35em] text-[clamp(2.2rem,7.2vw,7rem)] leading-[1.02] font-semibold tracking-[-0.045em]">
                <span className="tabular-nums transition-colors group-hover:text-accent">
                  <CountUp value={row.value} />+
                </span>
                <span className="text-white/55 transition-colors group-hover:text-white">{row.label}</span>
              </p>
              <span className="grid size-12 shrink-0 place-items-center rounded-full border border-white/25 transition-[background-color,transform,border-color] duration-300 ease-out-expo group-hover:-rotate-45 group-hover:border-accent group-hover:bg-accent sm:size-16">
                <ArrowRight className="size-5 sm:size-6" />
              </span>
            </Link>
          </Reveal>
        ))}
        <div className="h-px bg-white/25" />
      </div>
    </section>
  )
}
