import type { ReactNode } from "react"
import { Link, useLocation } from "react-router-dom"

import { editable } from "@/lib/site/editable"
import { useSite } from "@/lib/site/content"
import { legalPages } from "./pages"

/** The day the texts below last changed: move it with them. */
const UPDATED = "12 décembre 2026"

interface LegalPageProps {
  title: string
  intro: string
  children: ReactNode
}

/** A plain reading page: the terms, the privacy notice and the legal notice share it. */
export function LegalPage({ title, intro, children }: LegalPageProps) {
  const { pathname } = useLocation()
  return (
    <article className="mx-auto max-w-3xl px-5 py-10 sm:px-8 sm:py-16">
      <h1 className="text-4xl sm:text-5xl">{title}</h1>
      <p className="mt-4 text-lg text-muted-foreground">{intro}</p>
      <p className="mt-2 text-sm text-muted-foreground">Dernière mise à jour : {UPDATED}</p>
      <div className="mt-10 flex flex-col gap-10">{children}</div>
      <nav aria-label="Autres pages juridiques" className="mt-14 flex flex-wrap gap-x-6 gap-y-2 border-t border-border pt-6 text-sm">
        {legalPages
          .filter((page) => page.to !== pathname)
          .map((page) => (
            <Link key={page.to} to={page.to} className="font-medium text-primary underline-offset-4 hover:underline">
              {page.label}
            </Link>
          ))}
      </nav>
    </article>
  )
}

interface SectionProps {
  title: string
  children: ReactNode
}

export function Section({ title, children }: SectionProps) {
  return (
    <section>
      <h2 className="text-2xl">{title}</h2>
      <div className="mt-3 flex flex-col gap-3 leading-relaxed text-foreground/80 [&_a]:font-medium [&_a]:text-primary [&_a]:underline [&_a]:underline-offset-4 [&_li]:mt-1.5 [&_ul]:list-disc [&_ul]:pl-5">
        {children}
      </div>
    </section>
  )
}

/** The team's address, as written in the back office. */
export function TeamAddress() {
  const email = useSite()("footer.contact.email")
  if (!email) return <>l'équipe de Griote Project</>
  return (
    <a {...editable("footer.contact.email")} href={`mailto:${email}`}>
      {email}
    </a>
  )
}
