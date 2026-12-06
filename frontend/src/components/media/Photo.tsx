import { useState } from "react"
import { m } from "motion/react"

import { photoFor } from "@/lib/photos"
import { cn } from "@/lib/utils"

interface PhotoProps {
  /** A slot of assets/photos ("hero", "campus"…) or a ready address. */
  slot?: string
  src?: string
  alt?: string
  className?: string
  imgClassName?: string
  priority?: boolean
  /** For bands under a dark overlay: the placeholder is ink, not paper. */
  dark?: boolean
}

/** A photograph that fades in sharp once it is loaded; without a file, a warm placeholder holds the place. */
export function Photo({ slot, src, alt = "", className, imgClassName, priority, dark }: PhotoProps) {
  const url = src ?? (slot ? photoFor(slot) : undefined)
  const [loaded, setLoaded] = useState(false)
  return (
    <div className={cn("relative overflow-hidden", dark ? "bg-ink" : "bg-gradient-to-br from-secondary via-secondary to-gold-soft", className)}>
      {url && (
        <m.img
          src={url}
          alt={alt}
          loading={priority ? "eager" : "lazy"}
          decoding="async"
          onLoad={() => setLoaded(true)}
          initial={false}
          animate={{ opacity: loaded ? 1 : 0, scale: loaded ? 1 : 1.06, filter: loaded ? "blur(0px)" : "blur(12px)" }}
          transition={{ duration: 0.9, ease: [0.16, 1, 0.3, 1] }}
          className={cn("absolute inset-0 size-full object-cover", imgClassName)}
        />
      )}
    </div>
  )
}
