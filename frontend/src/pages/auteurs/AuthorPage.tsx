import { Link, useParams } from "react-router-dom"
import { useQuery } from "@tanstack/react-query"

import { AuthorBadges } from "@/components/author/AuthorBadges"
import { ContactAuthor } from "@/components/author/ContactAuthor"
import { DepotCard } from "@/components/content/DepotCard"
import { DetailBand } from "@/components/content/DetailBand"
import { EmptyState } from "@/components/content/EmptyState"
import { Globe, Link2 } from "@/components/icons"
import { DetailSkeleton } from "@/components/skeletons/ContentSkeletons"
import { Button } from "@/components/ui/button"
import { usePageMeta } from "@/hooks/usePageMeta"
import { assetUrl, initials } from "@/lib/assets"
import { COUNTRIES } from "@/lib/countries"
import { formatDate, fullName } from "@/lib/format"
import { getAuthor, getAuthorWorks } from "@/services/author.service"

export default function AuthorPage() {
  const { id = "" } = useParams()
  const { data: author, isLoading, isError } = useQuery({ queryKey: ["author", id], queryFn: () => getAuthor(id), retry: false })
  const { data: works = [] } = useQuery({ queryKey: ["author-works", id], queryFn: () => getAuthorWorks(id), enabled: !!author })
  usePageMeta(author ? `${fullName(author)} — Griote Project` : "Auteur — Griote Project", author?.bio?.slice(0, 160))

  if (isLoading) return <DetailSkeleton />
  if (isError || !author) {
    return (
      <div className="pt-20"><EmptyState
        title="Ce profil est introuvable"
        text="Seules les personnes qui ont un travail en ligne ont une page."
        action={<Button asChild variant="outline"><Link to="/depots">Retour aux mémoires</Link></Button>}
      /></div>
    )
  }

  const country = COUNTRIES.find((item) => item.code === author.country)?.name ?? author.country
  const links = [
    { label: "LinkedIn", href: author.linkedin_url, Icon: Link2 },
    { label: "GitHub", href: author.github_url, Icon: Link2 },
    { label: "Site web", href: author.website_url, Icon: Globe },
  ].filter((link) => link.href)

  return (
    <article>
      <DetailBand back={{ to: "/depots", label: "Mémoires" }} field="depots.detail.photo">
        <div className="flex items-center gap-4 sm:gap-6">
          <span className="grid size-20 shrink-0 place-items-center overflow-hidden rounded-full bg-white text-2xl font-semibold text-ink sm:size-28 sm:text-3xl">
            {author.profile_picture ? <img src={assetUrl(author.profile_picture)} alt="" className="size-full object-cover" /> : initials(author.first_name, author.last_name)}
          </span>
          <div className="min-w-0">
            <h1 className="text-[1.7rem] leading-tight break-words text-white sm:text-[2.6rem]">
              {fullName(author)} <AuthorBadges badges={author.badges} className="text-[0.8em]" />
            </h1>
            <p className="mt-1 text-white/75">{[country, `Membre depuis le ${formatDate(author.member_since)}`].filter(Boolean).join(" · ")}</p>
          </div>
        </div>
      </DetailBand>

      <div className="mx-auto grid max-w-5xl grid-cols-1 gap-12 px-5 py-10 sm:px-8 lg:grid-cols-[1fr_20rem] lg:gap-16">
        {(author.bio || links.length > 0) && (
          <section className="min-w-0">
            {author.bio && <p className="text-[1.08rem] leading-[1.75] break-words whitespace-pre-line text-foreground/85">{author.bio}</p>}
            {links.length > 0 && (
              <ul className="mt-5 flex flex-wrap gap-2">
                {links.map(({ label, href, Icon }) => (
                  <li key={label}>
                    <Button asChild variant="outline" size="sm" className="rounded-full">
                      <a href={href ?? undefined} target="_blank" rel="noreferrer nofollow"><Icon /> {label}</a>
                    </Button>
                  </li>
                ))}
              </ul>
            )}
          </section>
        )}
        {/* Before the works on a phone, beside them on a wide screen: it must not sit under a long list. */}
        <section className="min-w-0 lg:col-start-2 lg:row-span-2 lg:row-start-1">
          <h2 className="mb-4 text-2xl">Contact</h2>
          <ContactAuthor author={author} />
        </section>
        {works.length > 0 && (
          <section className="min-w-0 lg:col-start-1">
            <h2 className="mb-5 text-2xl">Travaux en ligne</h2>
            <div className="grid grid-cols-2 gap-5 sm:grid-cols-3">
              {works.map((depot) => <DepotCard key={depot.depot_id} depot={depot} />)}
            </div>
          </section>
        )}
      </div>
    </article>
  )
}
