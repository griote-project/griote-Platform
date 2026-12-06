import { useEffect } from "react"
import { useLocation } from "react-router-dom"
import { loadGsap } from "@/lib/gsap"
import { setSmoothScroller } from "@/lib/scroll"
import { EDIT_MODE } from "@/lib/site/content"

/**
 * Inertial scrolling for the public site, wired to the scroll-driven animations so that both
 * read the same position. It stays off for people who ask for less motion.
 */
export function SmoothScroll() {
  const { pathname } = useLocation()

  useEffect(() => {
    if (EDIT_MODE || window.matchMedia("(prefers-reduced-motion: reduce)").matches) return
    let stop: (() => void) | undefined
    let stopped = false
    Promise.all([import("lenis"), loadGsap()]).then(([{ default: Lenis }, { gsap, ScrollTrigger }]) => {
      if (stopped) return
      const lenis = new Lenis({
        duration: 1.15,
        easing: (t) => 1 - Math.pow(1 - t, 4),
        // Dialogs, drawers and menus scroll on their own.
        prevent: (node) => !!node.closest('[role="dialog"], [data-vaul-drawer], [data-radix-popper-content-wrapper], [cmdk-list]'),
      })
      setSmoothScroller(lenis)
      lenis.on("scroll", ScrollTrigger.update)
      const tick = (time: number) => lenis.raf(time * 1000)
      gsap.ticker.add(tick)
      gsap.ticker.lagSmoothing(0)
      stop = () => {
        gsap.ticker.remove(tick)
        lenis.destroy()
        setSmoothScroller(null)
      }
    })
    return () => {
      stopped = true
      stop?.()
    }
  }, [])

  useEffect(() => {
    // The new page has its own height: the triggers measure again once it has rendered.
    const id = window.setTimeout(() => void loadGsap().then(({ ScrollTrigger }) => ScrollTrigger.refresh()), 400)
    return () => window.clearTimeout(id)
  }, [pathname])

  return null
}
