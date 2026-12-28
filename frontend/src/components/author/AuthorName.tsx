import { Link } from "react-router-dom"

import { AuthorBadges } from "@/components/author/AuthorBadges"
import { fullName } from "@/lib/format"
import { cn } from "@/lib/utils"
import type { WorkBadge } from "@/types/author"

interface AuthorNameProps {
  person: { user_id: number | string; first_name: string; last_name: string; badges?: WorkBadge[] }
  className?: string
}

/** A name with its badges. It opens the author's page, which exists only for people with a work online. */
export function AuthorName({ person, className }: AuthorNameProps) {
  const name = fullName(person)
  if (!person.badges?.length) return <span className={className}>{name}</span>
  return (
    <span className={cn("inline-flex max-w-full items-center gap-1.5", className)}>
      <Link to={`/auteurs/${person.user_id}`} className="min-w-0 truncate underline-offset-4 hover:underline">{name}</Link>
      <AuthorBadges badges={person.badges} />
    </span>
  )
}
