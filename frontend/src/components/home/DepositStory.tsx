import { useEffect, useRef, useState, type ReactNode } from "react"
import { AnimatePresence, m, useMotionValue, useMotionValueEvent, useReducedMotion, useTransform, type MotionValue } from "motion/react"

import { BrowserFrame } from "@/components/media/Mockups"
import { ThesisCover } from "@/components/media/ThesisCover"
import { BadgeCheck, Check, Page, ShieldCheck, Upload, UserCircle } from "@/components/icons"
import { Button } from "@/components/ui/button"
import { loadGsap } from "@/lib/gsap"
import { cn } from "@/lib/utils"
import { editable } from "@/lib/site/editable"
import { useSite } from "@/lib/site/content"
import { Link } from "react-router-dom"

const icons = [UserCircle, Upload, ShieldCheck, BadgeCheck]

type Progress = MotionValue<number>

/** Text that types itself between two points of the scroll. */
function Typed({ p, text, from, to }: { p: Progress; text: string; from: number; to: number }) {
  const shown = useTransform(p, [from, to], [0, text.length], { clamp: true })
  const value = useTransform(shown, (n) => text.slice(0, Math.round(n)))
  return <m.span>{value}</m.span>
}

/** Fades and rises into place at a given point of the scroll. */
function At({ p, at, children, className }: { p: Progress; at: number; children: ReactNode; className?: string }) {
  const opacity = useTransform(p, [at, at + 0.025], [0, 1])
  const y = useTransform(p, [at, at + 0.025], [14, 0])
  const scale = useTransform(p, [at, at + 0.025], [0.92, 1])
  return (
    <m.div style={{ opacity, y, scale }} className={className}>
      {children}
    </m.div>
  )
}

function Tick({ p, at }: { p: Progress; at: number }) {
  const scale = useTransform(p, [at, at + 0.02, at + 0.035], [0, 1.25, 1])
  const empty = useTransform(p, [at - 0.005, at], [1, 0])
  return (
    <span className="relative grid size-[5.5cqw] shrink-0 place-items-center">
      <m.span style={{ opacity: empty }} className="absolute inset-0 rounded-full border border-input" />
      <m.span style={{ scale }} className="grid size-full place-items-center rounded-full bg-success text-white">
        <Check className="size-[3.4cqw]" />
      </m.span>
    </span>
  )
}

function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="flex flex-col gap-[0.8cqw]">
      <span className="text-[2.5cqw] text-muted-foreground">{label}</span>
      <div className="flex h-[7.4cqw] items-center rounded-[1.6cqw] border border-input px-[2.4cqw] text-[3cqw]">{children}</div>
    </div>
  )
}

/** One screen of the story: visible while the scroll is inside its quarter, gone before the next arrives. */
function Scene({ p, index, children }: { p: Progress; index: number; children: ReactNode }) {
  const start = index * 0.25
  const last = index === icons.length - 1
  const opacity = useTransform(p, last ? [start - 0.03, start + 0.01] : [start - 0.03, start + 0.01, start + 0.235, start + 0.26], last ? [0, 1] : [0, 1, 1, 0])
  const y = useTransform(p, last ? [start - 0.03, start + 0.01] : [start - 0.03, start + 0.01, start + 0.235, start + 0.26], last ? [30, 0] : [30, 0, 0, -30])
  return (
    <m.div style={{ opacity, y }} className="absolute inset-0 flex flex-col gap-[2.4cqw] p-[4.4cqw]">
      {children}
    </m.div>
  )
}

function Screens({ p }: { p: Progress }) {
  const button = useTransform(p, [0.17, 0.19], ["#111318", "#d9552b"])
  const upload = useTransform(p, [0.33, 0.41], ["0%", "100%"])
  const review = useTransform(p, [0.52, 0.7], ["0%", "100%"])
  const reads = useTransform(p, [0.86, 0.98], [0, 128], { clamp: true })
  const readsText = useTransform(reads, (n) => `${Math.round(n)} lectures`)

  return (
    <div className="@container relative aspect-[4/3] w-full overflow-hidden bg-white">
      <Scene p={p} index={0}>
        <p className="text-[4.2cqw] font-semibold tracking-tight">Créer un compte</p>
        <Field label="Prénom et nom">
          <Typed p={p} text="Aminata Diallo" from={0.02} to={0.075} />
        </Field>
        <Field label="Adresse e-mail">
          <Typed p={p} text="aminata@ucad.edu.sn" from={0.08} to={0.135} />
        </Field>
        <Field label="Mot de passe">
          <Typed p={p} text="••••••••••" from={0.14} to={0.165} />
        </Field>
        <m.div style={{ backgroundColor: button }} className="mt-[1cqw] grid h-[8cqw] place-items-center rounded-[1.8cqw] text-[3cqw] font-semibold text-white">
          Créer mon compte
        </m.div>
        <At p={p} at={0.2} className="flex items-center gap-[1.6cqw] text-[2.9cqw] font-medium text-success">
          <span className="grid size-[4.4cqw] place-items-center rounded-full bg-success text-white"><Check className="size-[2.8cqw]" /></span>
          Compte créé, un e-mail de vérification est parti
        </At>
      </Scene>

      <Scene p={p} index={1}>
        <p className="text-[4.2cqw] font-semibold tracking-tight">Déposer un mémoire</p>
        <Field label="Titre">
          <Typed p={p} text="Détection de la fraude au mobile money" from={0.265} to={0.325} />
        </Field>
        <div className="flex items-center gap-[2.4cqw] rounded-[1.8cqw] border border-border p-[2cqw]">
          <span className="grid size-[7cqw] place-items-center rounded-[1.4cqw] bg-secondary"><Page className="size-[3.6cqw]" /></span>
          <div className="min-w-0 flex-1">
            <p className="text-[2.8cqw] font-medium">memoire-final.pdf</p>
            <span className="mt-[1cqw] block h-[0.9cqw] overflow-hidden rounded-full bg-secondary">
              <m.span style={{ width: upload }} className="block h-full rounded-full bg-accent" />
            </span>
          </div>
          <span className="text-[2.5cqw] text-muted-foreground">2,3 Mo</span>
        </div>
        <p className="mt-[0.6cqw] text-[2.6cqw] font-medium text-muted-foreground">Justificatifs</p>
        {[
          ["Pièce d'identité", 0.42],
          ["Preuve d'inscription", 0.45],
          ["Preuve du travail", 0.48],
        ].map(([label, at]) => (
          <div key={label as string} className="flex items-center gap-[2.2cqw] rounded-[1.6cqw] border border-border px-[2.2cqw] py-[1.6cqw] text-[2.9cqw]">
            <Tick p={p} at={at as number} />
            {label}
          </div>
        ))}
      </Scene>

      <Scene p={p} index={2}>
        <div className="flex items-center justify-between">
          <p className="text-[4.2cqw] font-semibold tracking-tight">Relecture</p>
          <span className="flex items-center gap-[1.4cqw] text-[2.5cqw] text-muted-foreground">
            <span className="grid size-[5cqw] place-items-center rounded-full bg-ink text-[2.2cqw] font-semibold text-white">R</span>
            Relecteur
          </span>
        </div>
        <span className="block h-[1cqw] overflow-hidden rounded-full bg-secondary">
          <m.span style={{ width: review }} className="block h-full rounded-full bg-ink" />
        </span>
        {[
          ["Identité vérifiée", 0.53],
          ["Inscription confirmée", 0.6],
          ["Authenticité du travail", 0.67],
        ].map(([label, at]) => (
          <div key={label as string} className="flex items-center gap-[2.2cqw] rounded-[1.6cqw] border border-border px-[2.4cqw] py-[2.2cqw] text-[3cqw]">
            <Tick p={p} at={at as number} />
            {label}
          </div>
        ))}
        <At p={p} at={0.705} className="mt-[0.6cqw] rounded-[1.6cqw] bg-success/10 px-[2.4cqw] py-[2cqw] text-[3cqw] font-semibold text-success">
          Mémoire accepté
        </At>
      </Scene>

      <Scene p={p} index={3}>
        <div className="grid h-full grid-cols-[28cqw_1fr] items-center gap-[5cqw]">
          <At p={p} at={0.765}>
            <ThesisCover title="Détection de la fraude au mobile money par apprentissage automatique" year={2024} level="Master" institution="Université Cheikh Anta Diop" seed="3" />
          </At>
          <div className="flex flex-col gap-[2cqw]">
            <At p={p} at={0.8}>
              <p className="text-[5cqw] leading-tight font-semibold tracking-tight">Votre mémoire est en ligne.</p>
            </At>
            <At p={p} at={0.84} className="flex w-fit items-center gap-[1.6cqw] rounded-full bg-ink px-[2.6cqw] py-[1.4cqw] text-[2.7cqw] font-medium text-white">
              <BadgeCheck className="size-[3.4cqw] text-accent" /> Auteur vérifié
            </At>
            <At p={p} at={0.85}>
              <m.p className="text-[3.2cqw] text-muted-foreground tabular-nums">{readsText}</m.p>
            </At>
          </div>
        </div>
      </Scene>
    </div>
  )
}

/** The deposit, played by the scroll: the page stays still while the account, the files, the review and the publication follow one another. */
export function DepositStory() {
  const t = useSite()
  const steps = icons.map((icon, index) => ({ icon, field: `home.story.${index + 1}`, title: t(`home.story.${index + 1}.title`), text: t(`home.story.${index + 1}.text`) }))
  const reduce = useReducedMotion()
  const section = useRef<HTMLElement>(null)
  const progress = useMotionValue(reduce ? 1 : 0)
  const [active, setActive] = useState(reduce ? icons.length - 1 : 0)

  useMotionValueEvent(progress, "change", (value) => setActive(Math.min(icons.length - 1, Math.floor(value * 4 - 0.001 < 0 ? 0 : value * 4))))

  useEffect(() => {
    const element = section.current
    if (!element || reduce) return
    let context: { revert: () => void } | undefined
    let stopped = false
    loadGsap().then(({ gsap }) => {
      if (stopped) return
      context = gsap.context(() => {
        gsap.to(
          {},
          {
            ease: "none",
            scrollTrigger: {
              trigger: element,
              start: "top top",
              end: "+=300%",
              pin: true,
              scrub: 0.6,
              anticipatePin: 1,
              onUpdate: (self) => progress.set(self.progress),
            },
          },
        )
      }, element)
    })
    return () => {
      stopped = true
      context?.revert()
    }
  }, [reduce, progress])

  return (
    <section ref={section} className="bg-white">
      <div className="mx-auto flex min-h-svh max-w-7xl flex-col justify-center gap-6 px-5 pt-20 pb-6 sm:px-8 lg:grid lg:grid-cols-[0.75fr_1.25fr] lg:items-center lg:gap-16 lg:pt-24">
        <div className="flex flex-col gap-5 lg:gap-8">
          <h2 {...editable("home.story.title")} className="text-[2.1rem] sm:text-5xl">{t("home.story.title")}</h2>

          <ol className="relative hidden flex-col gap-1 lg:flex">
            {steps.map(({ icon: Icon, field, title, text }, index) => {
              const on = index === active
              return (
                <li key={field} className={cn("relative flex gap-5 rounded-2xl p-3 transition-colors duration-500", on && "bg-secondary")}>
                  {index < steps.length - 1 && (
                    <>
                      <span aria-hidden className="absolute top-[2.125rem] -bottom-[2.375rem] left-[calc(2.125rem-0.5px)] w-px bg-border" />
                      <span aria-hidden className={cn("absolute top-[2.125rem] -bottom-[2.375rem] left-[calc(2.125rem-0.5px)] w-px origin-top bg-accent transition-transform duration-700 ease-out-expo", index < active ? "scale-y-100" : "scale-y-0")} />
                    </>
                  )}
                  <span className={cn("relative grid size-11 shrink-0 place-items-center rounded-full transition-colors duration-500", index <= active ? "bg-ink text-white" : "bg-secondary text-muted-foreground")}>
                    <Icon className="size-5" />
                  </span>
                  <div className="flex flex-col justify-center">
                    <p {...editable(`${field}.title`)} className={cn("text-lg font-semibold transition-colors", on ? "text-foreground" : "text-muted-foreground")}>{title}</p>
                    <AnimatePresence initial={false}>
                      {on && (
                        <m.p {...editable(`${field}.text`)} initial={{ height: 0, opacity: 0 }} animate={{ height: "auto", opacity: 1 }} exit={{ height: 0, opacity: 0 }} transition={{ duration: 0.4, ease: [0.16, 1, 0.3, 1] }} className="overflow-hidden text-muted-foreground">
                          {text}
                        </m.p>
                      )}
                    </AnimatePresence>
                  </div>
                </li>
              )
            })}
          </ol>

          <div className="lg:hidden">
            <div className="mb-3 flex gap-1.5">
              {steps.map((step, index) => (
                <span key={step.field} className={cn("h-1 flex-1 rounded-full transition-colors duration-500", index <= active ? "bg-accent" : "bg-border")} />
              ))}
            </div>
            <p {...editable(`${steps[active].field}.title`)} className="text-lg font-semibold">{steps[active].title}</p>
            <p {...editable(`${steps[active].field}.text`)} className="text-muted-foreground">{steps[active].text}</p>
          </div>

          <Button asChild size="lg" variant="accent" className="hidden w-fit rounded-full lg:inline-flex">
            <Link to="/mon-compte/depot-creation" {...editable("home.story.cta")}>
              <Upload /> {t("home.story.cta")}
            </Link>
          </Button>
        </div>

        <BrowserFrame url="griote-project.lescracks.com" className="w-full">
          <Screens p={progress} />
        </BrowserFrame>
      </div>
    </section>
  )
}
