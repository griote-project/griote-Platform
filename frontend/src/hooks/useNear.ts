import { useEffect, useRef, useState } from "react"

/** Whether an element of a scrolling reader is on screen or about to be. */
export function useNear() {
  const holder = useRef<HTMLDivElement>(null)
  const [near, setNear] = useState(false)

  useEffect(() => {
    const element = holder.current
    if (!element) return
    const observer = new IntersectionObserver(([entry]) => setNear(entry.isIntersecting), {
      // The margin only applies to the element that scrolls, not to the window around it.
      root: element.closest("[data-scroller]"),
      rootMargin: "1000px 0px",
    })
    observer.observe(element)
    return () => observer.disconnect()
  }, [])

  return { holder, near }
}
