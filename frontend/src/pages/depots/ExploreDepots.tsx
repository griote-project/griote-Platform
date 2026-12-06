import { useMemo, useState } from "react"
import { useSearchParams } from "react-router-dom"
import { AnimatePresence, m } from "motion/react"

import { DepotCard } from "@/components/content/DepotCard"
import { EmptyState } from "@/components/content/EmptyState"
import { PageHeader } from "@/components/content/PageHeader"
import { Filter, Search, Xmark } from "@/components/icons"
import { EASE } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { Drawer, DrawerContent, DrawerHeader, DrawerTitle } from "@/components/ui/drawer"
import { useCategories, usePublishedDepots } from "@/hooks/useContent"
import { usePageMeta } from "@/hooks/usePageMeta"
import { cn } from "@/lib/utils"
import { CardSkeleton } from "@/components/skeletons/PageSkeleton"

const levels = [
  { value: "MASTER", label: "Master" },
  { value: "DOCTORATE", label: "Doctorat" },
]

interface ChipProps {
  active: boolean
  onClick: () => void
  children: string
}

function Chip({ active, onClick, children }: ChipProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={active}
      className={cn(
        "rounded-full border px-3.5 py-1.5 text-sm font-medium transition-[background-color,color,border-color,transform] duration-200 active:scale-95",
        active ? "border-ink bg-ink text-white" : "border-input bg-card text-foreground/80 hover:border-foreground/40",
      )}
    >
      {children}
    </button>
  )
}

interface FiltersProps {
  params: URLSearchParams
  set: (key: string, value: string | null) => void
  categories: { id: string; name: string }[]
  years: number[]
}

function Filters({ params, set, categories, years }: FiltersProps) {
  const toggle = (key: string, value: string) => set(key, params.get(key) === value ? null : value)
  return (
    <div className="flex flex-col gap-7">
      <fieldset className="flex flex-col gap-3">
        <legend className="mb-3 text-xs font-semibold tracking-[0.16em] text-muted-foreground uppercase">Niveau</legend>
        <div className="flex flex-wrap gap-2">
          {levels.map((level) => (
            <Chip key={level.value} active={params.get("niveau") === level.value} onClick={() => toggle("niveau", level.value)}>
              {level.label}
            </Chip>
          ))}
        </div>
      </fieldset>
      <fieldset>
        <legend className="mb-3 text-xs font-semibold tracking-[0.16em] text-muted-foreground uppercase">Domaine</legend>
        <div className="flex flex-wrap gap-2">
          {categories.map((category) => (
            <Chip key={category.id} active={params.get("categorie") === category.id} onClick={() => toggle("categorie", category.id)}>
              {category.name}
            </Chip>
          ))}
        </div>
      </fieldset>
      {years.length > 0 && (
        <fieldset>
          <legend className="mb-3 text-xs font-semibold tracking-[0.16em] text-muted-foreground uppercase">Année de soutenance</legend>
          <div className="flex flex-wrap gap-2">
            {years.map((year) => (
              <Chip key={year} active={params.get("annee") === String(year)} onClick={() => toggle("annee", String(year))}>
                {String(year)}
              </Chip>
            ))}
          </div>
        </fieldset>
      )}
    </div>
  )
}

export default function ExploreDepots() {
  usePageMeta("Mémoires et thèses — Griote Project", "Recherchez parmi les mémoires de master et les thèses de doctorat vérifiés par Griote Project.")
  const [params, setParams] = useSearchParams()
  const [open, setOpen] = useState(false)
  const { data: depots = [], isLoading } = usePublishedDepots()
  const { data: categories = [] } = useCategories()

  const set = (key: string, value: string | null) =>
    setParams(
      (previous) => {
        const next = new URLSearchParams(previous)
        if (value) next.set(key, value)
        else next.delete(key)
        return next
      },
      { replace: true },
    )

  const years = useMemo(() => [...new Set(depots.map((d) => d.defense_year).filter((y): y is number => !!y))].sort((a, b) => b - a), [depots])
  const categoryOptions = useMemo(() => categories.map((c) => ({ id: String(c.category_id), name: c.name })), [categories])

  const query = (params.get("q") ?? "").trim().toLowerCase()
  const results = useMemo(
    () =>
      depots.filter((depot) => {
        if (params.get("niveau") && depot.level !== params.get("niveau")) return false
        if (params.get("categorie") && String(depot.category_id) !== params.get("categorie")) return false
        if (params.get("annee") && String(depot.defense_year) !== params.get("annee")) return false
        if (!query) return true
        const haystack = [depot.title, depot.description, depot.institution, depot.discipline, depot.owner?.first_name, depot.owner?.last_name, ...(depot.tags?.map((t) => t.name) ?? [])]
          .join(" ")
          .toLowerCase()
        return query.split(/\s+/).every((word) => haystack.includes(word))
      }),
    [depots, params, query],
  )

  const activeFilters = ["niveau", "categorie", "annee"].filter((key) => params.get(key)).length

  return (
    <>
      <PageHeader site="depots">
        <div className="flex items-center gap-2 lg:w-[27rem]">
          <label className="flex h-12 flex-1 items-center gap-3 rounded-full bg-white px-5 text-ink transition-shadow focus-within:shadow-[0_0_0_4px_rgba(255,255,255,0.3)]">
            <Search className="size-5 shrink-0 text-muted-foreground" />
            <input
              type="search"
              value={params.get("q") ?? ""}
              onChange={(event) => set("q", event.target.value || null)}
              placeholder="Titre, auteur, université, discipline…"
              aria-label="Rechercher"
              className="min-w-0 flex-1 bg-transparent outline-none placeholder:text-muted-foreground/80"
            />
          </label>
          <Button variant="accent" size="icon-lg" className="relative rounded-full lg:hidden" onClick={() => setOpen(true)} aria-label="Filtres">
            <Filter />
            {activeFilters > 0 && <span className="absolute -top-1 -right-1 grid size-5 place-items-center rounded-full bg-white text-xs font-bold text-ink">{activeFilters}</span>}
          </Button>
        </div>
      </PageHeader>

      <div className="mx-auto grid max-w-7xl grid-cols-1 gap-10 px-5 py-6 sm:px-8 sm:py-8 lg:grid-cols-[14.5rem_1fr]">
        <aside className="hidden lg:block">
          <div className="sticky top-24">
            <Filters params={params} set={set} categories={categoryOptions} years={years} />
            {activeFilters > 0 && (
              <Button variant="ghost" size="sm" className="mt-6" onClick={() => setParams({}, { replace: true })}>
                <Xmark /> Effacer les filtres
              </Button>
            )}
          </div>
        </aside>

        <section aria-live="polite">
          <p className="mb-4 text-sm text-muted-foreground">
            {isLoading ? "Chargement…" : `${results.length} résultat${results.length > 1 ? "s" : ""}`}
          </p>
          <div className="grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 sm:gap-x-6 xl:grid-cols-4">
            {isLoading &&
              Array.from({ length: 8 }, (_, index) => <CardSkeleton key={index} />)}
            <AnimatePresence mode="popLayout" initial={false}>
              {!isLoading &&
                results.map((depot) => (
                  <m.div
                    key={depot.depot_id}
                    layout="position"
                    initial={{ opacity: 0, y: 16 }}
                    animate={{ opacity: 1, y: 0 }}
                    exit={{ opacity: 0 }}
                    transition={{ duration: 0.5, ease: EASE }}
                  >
                    <DepotCard depot={depot} />
                  </m.div>
                ))}
            </AnimatePresence>
          </div>
          {!isLoading && results.length === 0 && (
            <EmptyState
              title="Aucun mémoire ne correspond"
              text="Essayez d'autres mots, ou retirez un filtre."
              action={
                <Button variant="outline" onClick={() => setParams({}, { replace: true })}>
                  Tout afficher
                </Button>
              }
            />
          )}
        </section>
      </div>

      <Drawer open={open} onOpenChange={setOpen}>
        <DrawerContent>
          <DrawerHeader>
            <DrawerTitle>Filtrer</DrawerTitle>
          </DrawerHeader>
          <div className="max-h-[60dvh] overflow-y-auto px-5 pb-4">
            <Filters params={params} set={set} categories={categoryOptions} years={years} />
          </div>
          <div className="flex gap-3 border-t border-border p-5 pb-safe">
            <Button variant="outline" className="flex-1" onClick={() => setParams({}, { replace: true })}>
              Effacer
            </Button>
            <Button className="flex-1" onClick={() => setOpen(false)}>
              Voir {results.length} résultat{results.length > 1 ? "s" : ""}
            </Button>
          </div>
        </DrawerContent>
      </Drawer>
    </>
  )
}
