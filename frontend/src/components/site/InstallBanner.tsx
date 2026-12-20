import { useEffect, useState } from "react"
import { AnimatePresence, m } from "motion/react"

import { Download, ShareIos, Xmark } from "@/components/icons"
import { EASE } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { useSite } from "@/lib/site/content"
import { install, snoozeInstall, useInstallMode } from "@/lib/install"

// Long enough for the visitor to have read something: a banner on arrival is a banner closed.
const DELAY_MS = 20_000

/** On a phone, now and then: one button that puts the site on the home screen like an app. */
export function InstallBanner() {
  const mode = useInstallMode()
  const t = useSite()
  const [ready, setReady] = useState(false)
  const [steps, setSteps] = useState(false)

  useEffect(() => {
    const timer = window.setTimeout(() => setReady(true), DELAY_MS)
    return () => window.clearTimeout(timer)
  }, [])

  // The team's own message uses the same spot: it goes first.
  const shown = ready && mode !== null && !t("notice.text")

  return (
    <AnimatePresence>
      {shown && (
        <m.aside
          role="dialog"
          aria-label="Installer l'application"
          initial={{ opacity: 0, y: 32 }}
          animate={{ opacity: 1, y: 0 }}
          exit={{ opacity: 0, y: 32 }}
          transition={{ duration: 0.5, ease: EASE }}
          className="fixed inset-x-3 bottom-20 z-40 flex flex-col gap-3 rounded-2xl bg-ink p-4 text-white shadow-[0_24px_48px_-24px_rgba(0,0,0,0.6)] sm:left-auto sm:max-w-md lg:hidden"
        >
          <div className="flex items-start gap-3">
            <img src="/icon-192.png" alt="" width={44} height={44} className="size-11 shrink-0 rounded-xl" />
            <div className="min-w-0 flex-1">
              <p className="font-semibold">Installer l'application</p>
              <p className="mt-0.5 text-sm leading-snug text-white/70">Griote Project sur votre écran d'accueil, en un geste, sans passer par une boutique.</p>
            </div>
            <button type="button" onClick={snoozeInstall} aria-label="Plus tard" className="grid size-8 shrink-0 place-items-center rounded-full text-white/70 transition-colors hover:bg-white/10 hover:text-white">
              <Xmark className="size-4" />
            </button>
          </div>

          {mode === "ios" && steps && (
            <p className="rounded-xl bg-white/10 p-3 text-sm leading-snug">
              Touchez <ShareIos className="mx-0.5 inline size-4 align-text-bottom" /> <strong>Partager</strong> dans la barre de Safari, puis <strong>Sur l'écran d'accueil</strong>.
            </p>
          )}

          <div className="flex gap-2">
            {mode === "prompt" && (
              <Button onClick={() => void install()} className="h-11 flex-1 rounded-full bg-white text-ink hover:bg-white/90">
                <Download /> Installer l'application
              </Button>
            )}
            {mode === "ios" && !steps && (
              <Button onClick={() => setSteps(true)} className="h-11 flex-1 rounded-full bg-white text-ink hover:bg-white/90">
                <Download /> Installer l'application
              </Button>
            )}
            {mode === "ios" && steps && (
              <Button onClick={snoozeInstall} className="h-11 flex-1 rounded-full bg-white text-ink hover:bg-white/90">
                C'est compris
              </Button>
            )}
            <Button variant="ghost" onClick={snoozeInstall} className="h-11 rounded-full px-4 text-white/80 hover:bg-white/10 hover:text-white">
              Plus tard
            </Button>
          </div>
        </m.aside>
      )}
    </AnimatePresence>
  )
}
