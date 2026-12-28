import { useState } from "react"
import { Link, useLocation, useParams } from "react-router-dom"
import { useQuery } from "@tanstack/react-query"
import { m } from "motion/react"
import { toast } from "sonner"

import { useAuth } from "@/auth/useAuth"
import { AuthorCard } from "@/components/author/AuthorCard"
import { AuthorName } from "@/components/author/AuthorName"
import { DetailBand } from "@/components/content/DetailBand"
import { EmptyState } from "@/components/content/EmptyState"
import { Download, Lock, Page } from "@/components/icons"
import { ThesisCover } from "@/components/media/ThesisCover"
import { EASE, Reveal, SplitWords } from "@/components/motion/primitives"
import { Badge } from "@/components/ui/badge"
import { Button } from "@/components/ui/button"
import { usePageMeta } from "@/hooks/usePageMeta"
import { apiMessage } from "@/lib/errors"
import { formatDate, formatSize, fullName, institutionTypeLabel, levelLabel } from "@/lib/format"
import { downloadDepotDocument, getDepotById } from "@/services/depot.service"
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
  const [busy, setBusy] = useState<string | null>(null)
  const { data: depot, isLoading, isError } = useQuery({ queryKey: ["depot", id], queryFn: () => getDepotById(id) })

  usePageMeta(depot ? `${depot.title} — Griote Project` : "Mémoire — Griote Project", depot?.description?.slice(0, 160))
  const publication = depot?.kind === "PUBLICATION"

  if (isLoading) return <DetailSkeleton />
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
  const documents = depot.documents ?? []
  const first = documents[0]

  const download = async (documentId: string) => {
    setBusy(documentId)
    try {
      await downloadDepotDocument(depot.depot_id, documentId)
      toast.success("Téléchargement lancé : le fichier arrive dans vos téléchargements.")
    } catch (error) {
      toast.error(apiMessage(error, "Le téléchargement a échoué. Réessayez dans un instant."))
    } finally {
      setBusy(null)
    }
  }

  return (
    <article>
      <DetailBand back={publication ? { to: "/publications", label: "Publications" } : { to: "/depots", label: "Mémoires" }} field="depots.detail.photo" className="max-w-6xl pb-10 lg:pb-12">
        <div className="lg:grid lg:grid-cols-[19rem_1fr] lg:gap-16">
          <span className="hidden lg:block" />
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
        </div>
      </DetailBand>

      <div className="mx-auto grid max-w-6xl grid-cols-1 gap-8 px-5 pb-20 sm:px-8 lg:grid-cols-[19rem_1fr] lg:gap-16">
        <m.aside className="-mt-8 lg:sticky lg:top-24 lg:-mt-44 lg:self-start" initial={{ opacity: 0, y: 30, rotate: -3 }} animate={{ opacity: 1, y: 0, rotate: 0 }} transition={{ duration: 1, ease: EASE }}>
          <div className="mx-auto w-48 shadow-[0_30px_60px_-24px_rgba(17,19,24,0.55)] lg:w-full">
            <ThesisCover title={depot.title} year={depot.defense_year} level={publication ? "Publication" : levelLabel(depot.level)} institution={publication ? depot.research_unit : depot.institution} seed={String(depot.category_id ?? depot.depot_id)} />
          </div>
          {first &&
            (isAuthenticated ? (
              <Button size="lg" className="mt-6 w-full rounded-full" onClick={() => download(first.document_id)} disabled={busy === first.document_id}>
                <Download /> {busy === first.document_id ? "Téléchargement…" : "Télécharger le texte"}
              </Button>
            ) : (
              <Button asChild size="lg" className="mt-6 w-full rounded-full">
                <Link to="/connexion" state={{ from: location }}><Lock /> Se connecter pour lire</Link>
              </Button>
            ))}
        </m.aside>

        <div className="flex min-w-0 flex-col gap-10 pt-2 lg:pt-8">
          <Reveal>
            <p className="max-w-2xl text-[1.12rem] leading-[1.75] whitespace-pre-line text-foreground/85">{depot.description}</p>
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

          {documents.length > 0 && (
            <Reveal>
              <h2 className="mb-4 text-2xl">Fichiers</h2>
              <ul className="flex max-w-2xl flex-col gap-3">
                {documents.map((doc) => (
                  <li key={doc.document_id} className="flex items-center gap-4 rounded-2xl border border-border p-4">
                    <span className="grid size-11 shrink-0 place-items-center rounded-xl bg-secondary"><Page className="size-5" /></span>
                    <div className="min-w-0 flex-1">
                      <p className="truncate font-medium">{doc.filename}</p>
                      <p className="text-sm text-muted-foreground">{formatSize(doc.file_size)}</p>
                    </div>
                    {isAuthenticated ? (
                      <Button size="icon" variant="outline" className="rounded-full" aria-label={`Télécharger ${doc.filename}`} onClick={() => download(doc.document_id)} disabled={busy === doc.document_id}>
                        <Download />
                      </Button>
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
