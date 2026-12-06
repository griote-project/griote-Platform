import { cloneElement, Suspense } from "react"
import { AnimatePresence, m } from "motion/react"
import { useLocation, useOutlet } from "react-router-dom"

import { PageSkeleton } from "@/components/skeletons/PageSkeleton"
import { EASE } from "./primitives"
import { scrollToTop } from "@/lib/scroll"

/**
 * The page changes like a screen in an app: the new one slides in a few pixels while it fades,
 * and the page starts from the top again.
 */
export function PageTransition() {
  const location = useLocation()
  const outlet = useOutlet()

  return (
    <AnimatePresence mode="wait">
      <m.div
        key={location.pathname}
        initial={{ opacity: 0, y: 14 }}
        animate={{ opacity: 1, y: 0 }}
        exit={{ opacity: 0, y: -6 }}
        transition={{ duration: 0.38, ease: EASE }}
        onAnimationStart={scrollToTop}
      >
        <Suspense fallback={<PageSkeleton />}>{outlet && cloneElement(outlet, { key: location.pathname })}</Suspense>
      </m.div>
    </AnimatePresence>
  )
}
