import { Link } from "react-router-dom"

import { AuthorBadges } from "@/components/author/AuthorBadges"
import { ArrowRight } from "@/components/icons"
import { initials } from "@/lib/assets"
import { fullName } from "@/lib/format"
import type { WorkBadge } from "@/types/author"

interface AuthorCardProps {
  person: { user_id: number | string; first_name: string; last_name: string; badges?: WorkBadge[] }
}

/** Who wrote the work, at the end of its page: the whole card opens their profile. */
export function AuthorCard({ person }: AuthorCardProps) {
  return (
    <Link to={`/auteurs/${person.user_id}`} className="group flex max-w-2xl items-center gap-4 rounded-2xl border border-border p-4 transition-colors hover:bg-secondary/60 active:bg-secondary">
      <span className="grid size-12 shrink-0 place-items-center rounded-full bg-ink font-semibold text-white">{initials(person.first_name, person.last_name)}</span>
      <span className="min-w-0 flex-1">
        <span className="flex items-center gap-1.5 text-lg font-semibold">
          <span className="truncate">{fullName(person)}</span>
          <AuthorBadges badges={person.badges} />
        </span>
        <span className="block text-sm text-muted-foreground">Voir le profil et écrire à l'auteur</span>
      </span>
      <ArrowRight className="size-5 shrink-0 text-muted-foreground transition-transform group-hover:translate-x-1" />
    </Link>
  )
}
