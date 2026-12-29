import { useEffect } from "react"
import { Link, useLocation, useNavigate, useParams } from "react-router-dom"
import { useQueryClient } from "@tanstack/react-query"

import { useAuth } from "@/auth/useAuth"
import { AuthorCard } from "@/components/author/AuthorCard"
import { AuthorName } from "@/components/author/AuthorName"
import { Counts } from "@/components/content/Counts"
import { DetailBand } from "@/components/content/DetailBand"
import { EmptyState } from "@/components/content/EmptyState"
import { ExpandableText } from "@/components/content/ExpandableText"
import { BookOpen, Download, Lock, Mail } from "@/components/icons"
import { Reveal, SplitWords } from "@/components/motion/primitives"
import { ShareDepot } from "@/components/share/ShareDepot"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { useDepot } from "@/hooks/useDepot"
import { useDocumentDownload } from "@/hooks/useDocumentDownload"
import { usePageMeta } from "@/hooks/usePageMeta"
import { canRead, splitDocuments } from "@/lib/documents"
import { formatDate, formatSize, fullName, institutionTypeLabel, levelLabel } from "@/lib/format"
import { depotPath } from "@/lib/share"
import { DetailSkeleton } from "@/components/skeletons/ContentSkeletons"

interface FactProps {
  label: string
  value?: string | number | null
  /** Makes the value a link. */
  href?: string
}

function Fact({ label, value, href }: FactProps) {
  if (!value) return null
  return (
    <div className="flex items-baseline justify-between gap-6 border-b border-border py-3 text-[0.95rem]">
      <dt className="text-muted-foreground">{label}</dt>
      <dd className="text-right font-medium">
        {href ? <a href={href} target="_blank" rel="noreferrer" className="underline underline-offset-4 hover:text-accent">{value}</a> : value}
      </dd>
    </div>
  )
}

export default function DepotDetail() {
  const { id = "" } = useParams()
  const { isAuthenticated } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const client = useQueryClient()
  const { depot, savable, isLoading, isError } = useDepot(id)
  const { download, busy } = useDocumentDownload(String(depot?.depot_id ?? ""))

  // A link by number still opens the work, then shows the address made of its title.
  const path = depot && depotPath(depot)
  const moving = !!path && path !== `/depots/${id}`
  useEffect(() => {
    if (!moving) return
    client.setQueryData(["depot", path.slice("/depots/".length)], depot)
    navigate(path, { replace: true })
  }, [moving, path, depot, client, navigate])

  usePageMeta(depot ? `${depot.title} — Griote Project` : "Mémoire — Griote Project", depot?.description?.slice(0, 160))
  const publication = depot?.kind === "PUBLICATION"

  // The layout draws the page again at each address: only the final one is worth showing.
  if (isLoading || moving) return <DetailSkeleton />
  if (isError || !depot) {
    return (
      <div className="pt-20"><EmptyState
        title="Ce travail est introuvable"
        text="Il a peut-être été retiré ou son adresse a changé."
        action={<Button asChild variant="outline"><Link to="/depots">Retour aux mémoires</Link></Button>}
      /></div>
    )
  }

  const author = fullName(depot.owner)
  const { main, annexes } = splitDocuments(depot.documents)
  const reader = `${depotPath(depot)}/lire`

  return (
    <article>
      <DetailBand back={publication ? { to: "/publications", label: "Publications" } : { to: "/depots", label: "Mémoires" }} field="depots.detail.photo" className="max-w-6xl pb-10 lg:pb-12">
        <div className="flex flex-col gap-4">
            <div className="flex flex-wrap items-center gap-2">
              {publication && <Badge variant="default" className="bg-white text-ink">Publication</Badge>}
              {!publication && depot.level && <Badge variant="default" className="bg-white text-ink">{levelLabel(depot.level)}</Badge>}
              {depot.category && <Badge variant="gold">{depot.category.name}</Badge>}
            </div>
            <SplitWords text={depot.title} as="h1" className="text-[1.9rem] leading-[1.03] text-white sm:text-[2.8rem]" />
            {author && depot.owner && (
              <p className="flex items-center gap-3">
                <span className="grid size-9 place-items-center rounded-full bg-white text-sm font-semibold text-ink">{depot.owner?.first_name?.[0]}{depot.owner?.last_name?.[0]}</span>
                <AuthorName person={depot.owner} className="min-w-0 font-medium" />
              </p>
            )}
        </div>
      </DetailBand>

      <div className="mx-auto grid max-w-6xl grid-cols-1 gap-8 px-5 pt-6 pb-20 sm:px-8 lg:grid-cols-[1fr_20rem] lg:gap-16 lg:pt-10">
        <aside className="lg:sticky lg:top-24 lg:order-last lg:self-start">
          <div className="flex flex-col gap-3 rounded-2xl border border-border p-5">
            {main && isAuthenticated && (
              <>
                {canRead(main) && (
                  <Button asChild size="lg" className="w-full rounded-full"><Link to={reader}><BookOpen /> Lire en ligne</Link></Button>
                )}
                {savable ? (
                  <>
                    <Button size="lg" variant="outline" className="w-full rounded-full" onClick={() => download(main.document_id)} disabled={busy === main.document_id}>
                      <Download /> {publication ? "Télécharger l'article" : "Télécharger le mémoire"}
                    </Button>
                    <p className="text-center text-sm text-muted-foreground">{["PDF", formatSize(main.file_size)].filter(Boolean).join(" · ")}</p>
                  </>
                ) : (
                  <>
                    <Button asChild size="lg" variant="outline" className="w-full rounded-full"><Link to={`/auteurs/${depot.owner_id}`}><Mail /> Contacter l'auteur</Link></Button>
                    <p className="text-center text-sm text-muted-foreground">L'auteur n'autorise pas le téléchargement.</p>
                  </>
                )}
              </>
            )}
            {main && !isAuthenticated && (
              <Button asChild size="lg" className="w-full rounded-full">
                <Link to="/connexion" state={{ from: canRead(main) ? { pathname: reader } : location }}><Lock /> Se connecter pour lire</Link>
              </Button>
            )}
            {depot.status === "PUBLISHED" && <ShareDepot depot={depot} />}
            <Counts views={depot.view_count} downloads={depot.download_count} readOnly={depot.downloadable === false} className="justify-center" />
          </div>
        </aside>

        <div className="flex min-w-0 flex-col gap-10">
          <Reveal>
            {depot.description && (
              <section className="max-w-2xl">
                <h2 className="mb-3 text-2xl">Résumé</h2>
                <ExpandableText text={depot.description} />
              </section>
            )}
            {depot.tags && depot.tags.length > 0 && (
              <ul className="mt-6 flex flex-wrap gap-2">
                {depot.tags.map((tag) => (
                  <li key={tag.tag_id}><Badge variant="secondary">{tag.name}</Badge></li>
                ))}
              </ul>
            )}
          </Reveal>

          <Reveal>
            <dl className="max-w-2xl border-t border-border">
              {publication ? (
                <>
                  <Fact label="Unité de recherche" value={depot.research_unit} />
                  <Fact label="Revue ou conférence" value={depot.venue} />
                  <Fact label="DOI" value={depot.doi} href={depot.doi ? `https://doi.org/${depot.doi}` : undefined} />
                  <Fact label="Année" value={depot.defense_year} />
                </>
              ) : (
                <>
                  <Fact label="Établissement" value={[depot.institution, institutionTypeLabel(depot.institution_type)].filter(Boolean).join(" · ")} />
                  <Fact label="Discipline" value={depot.discipline} />
                  <Fact label="Direction" value={depot.supervisor} />
                  <Fact label="Soutenance" value={depot.defense_year} />
                </>
              )}
              <Fact label="Langue" value={depot.language} />
              <Fact label="Publié le" value={formatDate(depot.published_at)} />
            </dl>
          </Reveal>

          {annexes.length > 0 && (
            <Reveal>
              <h2 className="mb-4 text-2xl">Annexes</h2>
              <ul className="flex max-w-2xl flex-col gap-3">
                {annexes.map((doc) => (
                  <li key={doc.document_id} className="flex items-center gap-3 rounded-2xl border border-border p-4">
                    <div className="min-w-0 flex-1">
                      <p className="truncate font-medium">{doc.filename}</p>
                      <p className="text-sm text-muted-foreground">{formatSize(doc.file_size)}</p>
                    </div>
                    {isAuthenticated ? (
                      <>
                        {canRead(doc) && (
                          <Button asChild size="icon" variant="outline" className="rounded-full"><Link to={`${reader}/${doc.document_id}`} aria-label={`Lire ${doc.filename}`}><BookOpen /></Link></Button>
                        )}
                        {savable && (
                          <Button size="icon" variant="outline" className="rounded-full" aria-label={`Télécharger ${doc.filename}`} onClick={() => download(doc.document_id)} disabled={busy === doc.document_id}>
                            <Download />
                          </Button>
                        )}
                        {!savable && !canRead(doc) && <span className="text-sm text-muted-foreground">Sur demande</span>}
                      </>
                    ) : (
                      <Lock className="size-5 text-muted-foreground" aria-label="Réservé aux membres" />
                    )}
                  </li>
                ))}
              </ul>
            </Reveal>
          )}

          {depot.owner && !!depot.owner.badges?.length && (
            <Reveal>
              <h2 className="mb-4 text-2xl">{publication ? "Publié par" : "L'auteur"}</h2>
              <AuthorCard person={depot.owner} />
            </Reveal>
          )}
        </div>
      </div>
    </article>
  )
}
