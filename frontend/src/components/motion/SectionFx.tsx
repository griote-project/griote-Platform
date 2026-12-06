import { useEffect, useRef, type ReactNode } from "react"

import { loadGsap } from "@/lib/gsap"
import { cn } from "@/lib/utils"

interface SectionFxProps {
  children: ReactNode
  className?: string
}

/**
 * A section that enters from below as it comes up the screen and recedes a little, dimmed, as it
 * leaves through the top, so that the page reads as a sequence of scenes rather than one long sheet.
 */
export function SectionFx({ children, className }: SectionFxProps) {
  const ref = useRef<HTMLDivElement>(null)

  useEffect(() => {
    const element = ref.current
    if (!element || window.matchMedia("(prefers-reduced-motion: reduce)").matches) return
    let context: { revert: () => void } | undefined
    let stopped = false
    loadGsap().then(({ gsap }) => {
      if (stopped) return
      context = gsap.context(() => {
        gsap.fromTo(
          element,
          { y: 70, opacity: 0 },
          { y: 0, opacity: 1, ease: "none", scrollTrigger: { trigger: element, start: "top 98%", end: "top 62%", scrub: true } },
        )
        gsap.fromTo(
          element,
          { scale: 1, opacity: 1 },
          {
            scale: 0.95,
            opacity: 0.25,
            ease: "none",
            immediateRender: false,
            transformOrigin: "50% 100%",
            scrollTrigger: { trigger: element, start: "bottom 55%", end: "bottom -5%", scrub: true },
          },
        )
      }, element)
    })
    return () => {
      stopped = true
      context?.revert()
    }
  }, [])

  return (
    <div ref={ref} className={cn("will-change-transform", className)}>
      {children}
    </div>
  )
}
