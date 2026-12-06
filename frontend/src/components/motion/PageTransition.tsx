import { cloneElement, Suspense, useEffect, useRef, useState, type ReactNode } from "react"
import { AnimatePresence, m, type Variants } from "motion/react"
import { useLocation, useNavigationType, useOutlet } from "react-router-dom"

import { PageSkeleton } from "@/components/skeletons/PageSkeleton"
import { scrollToPosition, scrollToTop } from "@/lib/scroll"

import { EASE } from "./primitives"

type Move = "forward" | "back" | "through"

/** The tabs and the home page are one level; every step into a page is one level deeper. */
const level = (pathname: string) => Math.max(1, pathname.split("/").filter(Boolean).length)

// Material motion: a step into a page slides in from the side, a step back reverses it, and a jump
// between two top-level screens only fades through. The exit is short so the new screen is not kept waiting.
const variants: Variants = {
  enter: (move: Move) => ({ opacity: 0, x: move === "forward" ? 28 : move === "back" ? -28 : 0, scale: move === "through" ? 0.97 : 1 }),
  center: { opacity: 1, x: 0, scale: 1, transition: { duration: 0.3, ease: EASE } },
  exit: (move: Move) => ({ opacity: 0, x: move === "forward" ? -28 : move === "back" ? 28 : 0, transition: { duration: 0.12, ease: "easeIn" } }),
}

/**
 * The page changes like a screen in an app, in the direction of the step taken, and going back
 * returns to where the previous screen was left instead of its top.
 */
export function PageTransition({ fallback = <PageSkeleton /> }: { fallback?: ReactNode }) {
  const location = useLocation()
  const navigation = useNavigationType()
  const outlet = useOutlet()
  const positions = useRef(new Map<string, number>())

  // The direction is known the moment the path changes, before the exit of the old screen starts.
  const [step, setStep] = useState<{ pathname: string; move: Move }>({ pathname: location.pathname, move: "through" })
  if (step.pathname !== location.pathname) {
    const from = level(step.pathname)
    const to = level(location.pathname)
    setStep({ pathname: location.pathname, move: to > from ? "forward" : to < from ? "back" : "through" })
  }
  const move = step.move

  useEffect(() => {
    const positionsOfScreens = positions.current
    const key = location.key
    return () => {
      positionsOfScreens.set(key, window.scrollY)
    }
  }, [location.key])

  const placeScroll = () => {
    const saved = positions.current.get(location.key)
    if (navigation === "POP" && saved !== undefined) scrollToPosition(saved)
    else scrollToTop()
  }

  return (
    <AnimatePresence mode="wait" custom={move}>
      <m.div key={location.pathname} custom={move} variants={variants} initial="enter" animate="center" exit="exit" onAnimationStart={placeScroll}>
        <Suspense fallback={fallback}>{outlet && cloneElement(outlet, { key: location.pathname })}</Suspense>
      </m.div>
    </AnimatePresence>
  )
}
