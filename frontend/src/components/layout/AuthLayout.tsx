import { Suspense } from "react"
import { MotionConfig, m } from "motion/react"
import { Link, Outlet } from "react-router-dom"

import { Logo } from "@/components/brand/Logo"
import { LogoLoader } from "@/components/brand/LogoLoader"
import { HeroBackdrop } from "@/components/home/HeroBackdrop"
import { EASE } from "@/components/motion/primitives"
import { Accented, EditBadge } from "@/components/site/editable"
import { editable } from "@/lib/site/editable"
import { useSite } from "@/lib/site/content"

/** Sign-in and sign-up: the form on one side, an inset panel of photographs and one sentence on the other. */
export default function AuthLayout() {
  const t = useSite()
  const quote = t("auth.quote.text")
  return (
    <MotionConfig reducedMotion="user">
      <div className="grid min-h-dvh gap-4 bg-white p-0 lg:grid-cols-[1fr_1.05fr] lg:p-4">
        <div className="flex flex-col px-5 pt-safe pb-8 sm:px-10">
          <header className="flex h-[4.5rem] items-center justify-between">
            <Logo />
            <Link to="/" className="rounded-full px-4 py-2 text-sm font-medium text-muted-foreground transition-colors hover:bg-secondary hover:text-foreground">Retour au site</Link>
          </header>
          <main className="mx-auto flex w-full max-w-xl flex-1 flex-col justify-center py-4">
            <Suspense fallback={<LogoLoader className="min-h-[30dvh]" />}>
              <Outlet />
            </Suspense>
          </main>
        </div>
        <aside className="relative hidden overflow-hidden rounded-[2rem] bg-ink text-white lg:block">
          <HeroBackdrop field="auth.photos" />
          <div className="absolute inset-0 bg-gradient-to-t from-ink/90 via-ink/30 to-ink/20" />
          <EditBadge field="auth.photos" className="top-4 bottom-auto" />
          {quote && (
            <m.figure className="absolute inset-x-12 bottom-12 max-w-lg" initial={{ opacity: 0, y: 24 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 1, ease: EASE, delay: 0.3 }}>
              <blockquote {...editable("auth.quote.text")} className="text-[2.6rem] leading-[1.08] font-semibold tracking-[-0.03em]">
                <Accented value={quote} />
              </blockquote>
              <figcaption {...editable("auth.quote.author")} className="mt-4 text-sm text-white/70">{t("auth.quote.author")}</figcaption>
            </m.figure>
          )}
        </aside>
      </div>
    </MotionConfig>
  )
}
