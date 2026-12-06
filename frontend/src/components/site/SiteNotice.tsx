import { useState } from "react"
import { AnimatePresence, m } from "motion/react"

import { ArrowRight, Xmark } from "@/components/icons"
import { EASE } from "@/components/motion/primitives"
import { editable } from "@/lib/site/editable"
import { EDIT_MODE, useSite } from "@/lib/site/content"

const DISMISSED = "griote.notice.dismissed"

/** The message the team puts on every page, until the reader closes it; a new message shows again. */
export function SiteNotice() {
  const t = useSite()
  const message = t("notice.text")
  const label = t("notice.link.label")
  const href = t("notice.link.url")
  const [dismissed, setDismissed] = useState(() => sessionStorage.getItem(DISMISSED))
  const shown = !!message && (EDIT_MODE || dismissed !== message)

  const close = () => {
    sessionStorage.setItem(DISMISSED, message)
    setDismissed(message)
  }

  return (
    <AnimatePresence>
      {shown && (
        <m.aside
          role="status"
          initial={{ opacity: 0, y: 24 }}
          animate={{ opacity: 1, y: 0 }}
          exit={{ opacity: 0, y: 24 }}
          transition={{ duration: 0.5, ease: EASE, delay: 0.4 }}
          className="fixed inset-x-3 bottom-20 z-30 flex items-start gap-3 rounded-2xl bg-ink p-4 text-white shadow-[0_24px_48px_-24px_rgba(0,0,0,0.6)] sm:left-auto sm:max-w-md lg:right-5 lg:bottom-5"
        >
          <div className="min-w-0 flex-1 text-[0.95rem] leading-snug">
            <p {...editable("notice.text")}>{message}</p>
            {label && /^https?:\/\//.test(href) && (
              <a {...editable("notice.link.label")} href={href} target="_blank" rel="noreferrer" className="mt-2 inline-flex items-center gap-1.5 font-semibold text-accent">
                {label} <ArrowRight className="size-4" />
              </a>
            )}
          </div>
          <button type="button" onClick={close} aria-label="Fermer le message" className="grid size-8 shrink-0 place-items-center rounded-full text-white/70 transition-colors hover:bg-white/10 hover:text-white">
            <Xmark className="size-4" />
          </button>
        </m.aside>
      )}
    </AnimatePresence>
  )
}
