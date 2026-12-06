import { useEffect, useState } from "react"
import { AnimatePresence, m, useReducedMotion } from "motion/react"

import { useSiteImages } from "@/lib/site/content"

const INTERVAL = 6500

/** The pictures of a site field, one after the other, each drifting slowly while it is on screen. */
export function HeroBackdrop({ field }: { field: string }) {
  const reduce = useReducedMotion()
  const photos = useSiteImages(field)
  const [index, setIndex] = useState(0)

  useEffect(() => {
    if (photos.length < 2 || reduce) return
    const timer = window.setInterval(() => setIndex((current) => (current + 1) % photos.length), INTERVAL)
    return () => window.clearInterval(timer)
  }, [photos.length, reduce])

  if (photos.length === 0) return <div className="absolute inset-0 bg-gradient-to-br from-ink via-ink to-gold-deep/60" />

  // The series may have just been shortened from the back office.
  const current = photos[index % photos.length]

  return (
    <div className="absolute inset-0 bg-ink">
      <AnimatePresence initial={false}>
        <m.img
          key={current}
          src={current}
          alt=""
          decoding="async"
          initial={{ opacity: 0, scale: reduce ? 1 : 1.12 }}
          animate={{ opacity: 1, scale: 1 }}
          exit={{ opacity: 0, transition: { duration: 1.4, ease: "easeInOut" } }}
          transition={{ opacity: { duration: 1.4, ease: "easeInOut" }, scale: { duration: INTERVAL / 1000 + 2, ease: "linear" } }}
          className="absolute inset-0 size-full object-cover"
        />
      </AnimatePresence>
    </div>
  )
}
