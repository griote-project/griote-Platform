import { useMemo, useState, type FormEvent } from "react"
import { Link, useNavigate } from "react-router-dom"
import { m } from "motion/react"

import { useAuth } from "@/auth/useAuth"
import { AnnouncementCard } from "@/components/content/AnnouncementCard"
import { ArticleCard } from "@/components/content/ArticleCard"
import { SectionHeading } from "@/components/content/SectionHeading"
import { ArrowRight, Search, Upload } from "@/components/icons"
import { DepositStory } from "@/components/home/DepositStory"
import { Figures } from "@/components/home/Figures"
import { HeroBackdrop } from "@/components/home/HeroBackdrop"
import { SearchDemo } from "@/components/home/SearchDemo"
import { ThesisCover } from "@/components/media/ThesisCover"
import { EASE, Magnetic, Reveal, SplitWords, Stagger, StaggerItem } from "@/components/motion/primitives"
import { SectionFx } from "@/components/motion/SectionFx"
import { EditBadge } from "@/components/site/editable"
import { editable } from "@/lib/site/editable"
import { SitePhoto } from "@/components/site/SitePhoto"
import { Button } from "@/components/ui/button"
import { useAnnouncements, useCategories, usePublishedArticles, usePublishedDepots } from "@/hooks/useContent"
import { usePageMeta } from "@/hooks/usePageMeta"
import { fullName, levelLabel } from "@/lib/format"
import { readAccent } from "@/lib/site/accent"
import { useSite } from "@/lib/site/content"
import { ArticleGridSkeleton } from "@/components/skeletons/ContentSkeletons"
import { CardSkeleton } from "@/components/skeletons/PageSkeleton"

function Hero() {
  const t = useSite()
  const title = readAccent(t("home.hero.title"))
  const { isAuthenticated } = useAuth()
  const navigate = useNavigate()
  const [query, setQuery] = useState("")

  const submit = (event: FormEvent) => {
    event.preventDefault()
    navigate(query.trim() ? `/depots?q=${encodeURIComponent(query.trim())}` : "/depots")
  }

  return (
    <section className="relative isolate flex min-h-[calc(100svh-4.5rem)] w-full flex-col justify-start overflow-hidden bg-ink text-white lg:min-h-svh">
      <HeroBackdrop field="home.hero.photos" />
      <div className="absolute inset-0 bg-gradient-to-t from-ink/55 via-ink/55 to-ink/85" />
      <EditBadge field="home.hero.photos" className="top-[4.25rem] bottom-auto sm:top-24" />
      <div className="relative mx-auto flex w-full max-w-6xl flex-col items-center gap-6 px-5 pt-[calc(4rem+7svh)] pb-8 text-center sm:gap-8 lg:pt-[calc(4.5rem+8svh)]">
        <div {...editable("home.hero.title")}>
          <SplitWords
            text={title.text}
            emphasis={title.emphasis}
            className="text-[clamp(2.9rem,min(9vw,14svh),8rem)] leading-[0.95] text-white"
            delay={0.1}
          />
        </div>
        <m.p {...editable("home.hero.text")} className="max-w-2xl text-lg text-white/85 sm:text-2xl" initial={{ opacity: 0, y: 14 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.8, ease: EASE, delay: 0.6 }}>
          {t("home.hero.text")}
        </m.p>
        <m.div className="flex w-full flex-col items-stretch gap-3 sm:w-auto sm:flex-row sm:items-center" initial={{ opacity: 0, y: 18 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.8, ease: EASE, delay: 0.75 }}>
          <form
            onSubmit={submit}
            className="flex w-full items-center gap-2 rounded-full bg-white p-1.5 pl-5 text-ink shadow-[0_18px_40px_-18px_rgba(0,0,0,0.6)] transition-shadow focus-within:shadow-[0_0_0_4px_rgba(255,255,255,0.28)] sm:w-[36rem]"
          >
            <Search className="size-5 shrink-0 text-muted-foreground" />
            <input value={query} onChange={(event) => setQuery(event.target.value)} {...editable("home.hero.search")} placeholder={t("home.hero.search")} aria-label={t("home.hero.search")} className="h-12 min-w-0 flex-1 bg-transparent text-lg outline-none placeholder:text-muted-foreground/80" />
            <Button type="submit" size="lg" className="rounded-full" aria-label="Explorer"><span className="hidden sm:inline">Explorer</span><ArrowRight className="sm:hidden" /></Button>
          </form>
          <Magnetic>
            <Button asChild size="lg" variant="accent" className="w-full rounded-full sm:w-auto">
              <Link to={isAuthenticated ? "/mon-compte/depot-creation" : "/inscription"} {...editable("home.hero.cta")}>
                <Upload /> {t("home.hero.cta")}
              </Link>
            </Button>
          </Magnetic>
        </m.div>
      </div>
    </section>
  )
}

function Shelf() {
  const t = useSite()
  const { data: depots = [], isLoading } = usePublishedDepots()
  const items = depots.slice(0, 8)
  return (
    <section className="bg-white py-16 sm:py-24">
      <div className="mx-auto max-w-7xl px-5 sm:px-8">
        <div {...editable("home.shelf.title")}><SectionHeading title={t("home.shelf.title")} to="/depots" linkLabel="Tout voir" /></div>
      </div>
      <div className="scrollbar-none flex snap-x gap-5 overflow-x-auto scroll-pl-5 px-5 pb-10 sm:scroll-pl-8 sm:gap-7 sm:px-8 xl:scroll-pl-[max(2rem,calc((100vw-80rem)/2+2rem))] xl:px-[max(2rem,calc((100vw-80rem)/2+2rem))]">
        {isLoading &&
          Array.from({ length: 5 }, (_, index) => (
            <div key={index} className="w-44 shrink-0 sm:w-52">
              <CardSkeleton />
            </div>
          ))}
        {items.map((depot, index) => (
          <m.div key={depot.depot_id} className="w-44 shrink-0 snap-start sm:w-52" initial={{ opacity: 0, y: 40 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true, margin: "0px 0px -5% 0px" }} transition={{ duration: 0.8, ease: EASE, delay: index * 0.06 }}>
            <Link to={`/depots/${depot.depot_id}`} className="group block">
              <m.div whileHover={{ y: -10, rotate: -2 }} whileTap={{ scale: 0.97 }} transition={{ type: "spring", stiffness: 340, damping: 20 }}>
                <ThesisCover title={depot.title} year={depot.defense_year} level={levelLabel(depot.level)} institution={depot.institution} seed={String(depot.category_id ?? depot.depot_id)} />
              </m.div>
              <p className="mt-4 line-clamp-2 leading-snug font-semibold transition-colors group-hover:text-accent">{depot.title}</p>
              <p className="mt-1 truncate text-sm text-muted-foreground">{fullName(depot.owner)}</p>
            </Link>
          </m.div>
        ))}
      </div>
    </section>
  )
}

function Read() {
  const t = useSite()
  return (
    <section className="relative isolate overflow-hidden bg-ink text-white">
      <SitePhoto field="home.read.photo" dark className="absolute inset-0 -z-10 opacity-70" />
      <EditBadge field="home.read.photo" />
      <div className="absolute inset-0 -z-10 bg-gradient-to-r from-ink/90 via-ink/60 to-ink/30" />
      <div className="mx-auto grid max-w-7xl grid-cols-1 items-center gap-10 px-5 py-16 sm:px-8 sm:py-24 lg:grid-cols-[0.8fr_1.2fr] lg:gap-20">
        <div className="flex flex-col items-start gap-6">
          <Reveal><h2 {...editable("home.read.title")} className="text-[2.2rem] text-white sm:text-5xl">{t("home.read.title")}</h2></Reveal>
          <Reveal delay={0.08}><p {...editable("home.read.text")} className="max-w-md text-lg text-white/80">{t("home.read.text")}</p></Reveal>
          <Reveal delay={0.16}>
            <Button asChild size="lg" variant="accent" className="rounded-full">
              <Link to="/depots" {...editable("home.read.cta")}>{t("home.read.cta")} <ArrowRight /></Link>
            </Button>
          </Reveal>
        </div>
        <Reveal delay={0.1}><SearchDemo /></Reveal>
      </div>
    </section>
  )
}

function FiguresBlock() {
  const { data: depots = [] } = usePublishedDepots()
  const { data: categories = [] } = useCategories()
  const { data: articles = [] } = usePublishedArticles()
  const institutions = useMemo(() => new Set(depots.map((depot) => depot.institution).filter(Boolean)).size, [depots])
  return <Figures depots={depots.length} institutions={institutions} domains={categories.length} articles={articles.length} />
}

function Blog() {
  const t = useSite()
  const { data: articles = [], isLoading } = usePublishedArticles()
  if (articles.length === 0 && !isLoading) return null
  return (
    <section className="mx-auto max-w-7xl px-5 py-16 sm:px-8 sm:py-24">
      <div {...editable("home.blog.title")}><SectionHeading title={t("home.blog.title")} to="/articles" linkLabel="Tous les articles" /></div>
      {isLoading && <ArticleGridSkeleton count={3} />}
      <Stagger className="grid grid-cols-1 gap-x-8 gap-y-12 sm:grid-cols-2 lg:grid-cols-3">
        {articles.slice(0, 3).map((article) => (
          <StaggerItem key={article.article_id}><ArticleCard article={article} /></StaggerItem>
        ))}
      </Stagger>
    </section>
  )
}

function News() {
  const t = useSite()
  const { data: announcements = [] } = useAnnouncements()
  if (announcements.length === 0) return null
  return (
    <section className="bg-secondary">
    <div className="mx-auto max-w-7xl px-5 py-16 sm:px-8 sm:py-24">
      <div {...editable("home.news.title")}><SectionHeading title={t("home.news.title")} to="/annonces" linkLabel="Toutes les annonces" /></div>
      <Stagger className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        {announcements.slice(0, 4).map((announcement) => (
          <StaggerItem key={announcement.announcement_id}><AnnouncementCard announcement={announcement} /></StaggerItem>
        ))}
      </Stagger>
    </div>
    </section>
  )
}

function Closing() {
  const t = useSite()
  const { isAuthenticated } = useAuth()
  return (
    <section className="px-3 pb-3 sm:px-5 sm:pb-5">
      <Reveal className="relative mx-auto max-w-[96rem] overflow-hidden rounded-[2rem] bg-ink text-white sm:rounded-[2.5rem]">
        <SitePhoto field="home.closing.photo" dark className="absolute inset-0 opacity-55" />
        <EditBadge field="home.closing.photo" />
        <div className="absolute inset-0 bg-gradient-to-r from-ink/90 via-ink/50 to-transparent" />
        <div className="relative flex min-h-[26rem] max-w-2xl flex-col items-start justify-end gap-6 p-8 sm:min-h-[32rem] sm:p-14">
          <h2 {...editable("home.closing.title")} className="text-[2.4rem] text-white sm:text-6xl">{t("home.closing.title")}</h2>
          <Magnetic>
            <Button asChild size="lg" variant="accent" className="rounded-full">
              <Link to={isAuthenticated ? "/mon-compte/depot-creation" : "/inscription"}>
                {isAuthenticated ? "Déposer un mémoire" : "Créer mon compte"} <ArrowRight />
              </Link>
            </Button>
          </Magnetic>
        </div>
      </Reveal>
    </section>
  )
}

export default function Home() {
  usePageMeta("Griote Project — mémoires de master tech d'Afrique", "Lisez, recherchez et déposez des mémoires de master en informatique et technologies vérifiés à la main.")
  return (
    <>
      <Hero />
      <SectionFx><Shelf /></SectionFx>
      <SectionFx><Read /></SectionFx>
      <DepositStory />
      <SectionFx><FiguresBlock /></SectionFx>
      <SectionFx><Blog /></SectionFx>
      <SectionFx><News /></SectionFx>
      <SectionFx><Closing /></SectionFx>
    </>
  )
}
