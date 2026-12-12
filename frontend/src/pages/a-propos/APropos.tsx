import { Link } from "react-router-dom"

import { ArrowRight } from "@/components/icons"
import { photoCredits } from "@/lib/photoCredits"
import { EditBadge } from "@/components/site/editable"
import { editable } from "@/lib/site/editable"
import { SitePhoto } from "@/components/site/SitePhoto"
import { Reveal, SplitWords, Stagger, StaggerItem } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { usePageMeta } from "@/hooks/usePageMeta"
import { readAccent } from "@/lib/site/accent"
import { useSite } from "@/lib/site/content"

export default function APropos() {
  const t = useSite()
  const title = readAccent(t("about.hero.title"))
  const pillars = [1, 2, 3].map((n) => ({ field: `about.pillar.${n}`, title: t(`about.pillar.${n}.title`), text: t(`about.pillar.${n}.text`) }))
  usePageMeta("Le projet — Griote Project", "Griote Project préserve et diffuse la recherche africaine en technologies.")
  return (
    <>
      <section className="relative isolate flex min-h-[26rem] items-end overflow-hidden bg-ink text-white lg:min-h-[30rem]">
        <SitePhoto field="about.hero.photo" dark className="absolute inset-0 -z-10 opacity-70" />
        <div className="absolute inset-0 -z-10 bg-gradient-to-t from-ink/90 via-ink/40 to-ink/30" />
        <div className="pointer-events-none absolute inset-x-0 top-0 -z-10 h-32 bg-gradient-to-b from-ink/75 to-transparent" />
        <div className="mx-auto w-full max-w-7xl px-5 pt-28 pb-16 sm:px-8 sm:pb-24 lg:pb-28">
          <div {...editable("about.hero.title")}>
            <SplitWords text={title.text} emphasis={title.emphasis} className="max-w-4xl text-[2.4rem] leading-[0.98] text-white sm:text-[4.2rem]" />
          </div>
        </div>
        <EditBadge field="about.hero.photo" className="top-[4.25rem] bottom-auto sm:top-24" />
      </section>

      <section className="mx-auto max-w-7xl px-5 py-12 sm:px-8 sm:py-16">
        <Stagger className="grid gap-10 md:grid-cols-3 md:gap-0">
          {pillars.map(({ field, title, text }) => (
            <StaggerItem key={field} className="flex flex-col gap-4 border-l-[3px] border-[#edc546] pl-6 md:pr-8">
              <h2 {...editable(`${field}.title`)} className="text-3xl">{title}</h2>
              <p {...editable(`${field}.text`)} className="text-[1.02rem] leading-[1.75] text-muted-foreground">{text}</p>
            </StaggerItem>
          ))}
        </Stagger>
      </section>

      <section className="bg-secondary">
      <div className="mx-auto grid max-w-7xl grid-cols-1 items-center gap-10 px-5 py-12 sm:px-8 sm:py-16 lg:grid-cols-2 lg:gap-20">
        <Reveal><div {...editable("about.team.photo")}><SitePhoto field="about.team.photo" className="aspect-[5/4] rounded-[2rem]" /></div></Reveal>
        <Reveal delay={0.1} className="flex flex-col items-start gap-6">
          <h2 {...editable("about.team.title")} className="text-[2.2rem] sm:text-5xl">{t("about.team.title")}</h2>
          <Button asChild size="lg" className="rounded-full">
            <Link to="/a-propos/bureau-executif" {...editable("about.team.cta")}>{t("about.team.cta")} <ArrowRight /></Link>
          </Button>
        </Reveal>
      </div>
      </section>

      <section className="px-3 py-3 sm:px-5 sm:py-5">
        <Reveal className="relative mx-auto max-w-[96rem] overflow-hidden rounded-[2rem] bg-ink text-white sm:rounded-[2.5rem]">
          <SitePhoto field="about.closing.photo" dark className="absolute inset-0 opacity-55" />
          <EditBadge field="about.closing.photo" className="top-4 bottom-auto" />
          <div className="absolute inset-0 bg-gradient-to-r from-ink/90 via-ink/50 to-transparent" />
          <div className="relative flex min-h-[22rem] max-w-2xl flex-col items-start justify-end gap-6 p-8 sm:p-14">
            <h2 {...editable("about.closing.title")} className="text-[2.2rem] text-white sm:text-5xl">{t("about.closing.title")}</h2>
            <Button asChild size="lg" variant="accent" className="rounded-full">
              <Link to="/inscription" {...editable("about.closing.cta")}>{t("about.closing.cta")} <ArrowRight /></Link>
            </Button>
          </div>
        </Reveal>
      </section>

      <section className="mx-auto max-w-7xl px-5 pb-16 sm:px-8">
        <details className="group border-t border-border pt-6 text-sm text-muted-foreground">
          <summary className="cursor-pointer font-medium text-foreground">Crédits photographiques</summary>
          <ul className="mt-4 grid grid-cols-1 gap-x-8 gap-y-2 sm:grid-cols-2">
            {photoCredits.map((credit) => (
              <li key={credit.url}>
                <a href={credit.url} target="_blank" rel="noreferrer" className="underline-offset-4 hover:underline">{credit.title}</a>, {credit.author}, {credit.license}, via Wikimedia Commons
              </li>
            ))}
          </ul>
        </details>
      </section>
    </>
  )
}
