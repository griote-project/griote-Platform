import type Lenis from "lenis"

let instance: Lenis | null = null

export function setSmoothScroller(lenis: Lenis | null) {
  instance = lenis
}

/** Back to the top of the page, instantly, whichever scroller is in charge. */
export function scrollToTop() {
  if (instance) instance.scrollTo(0, { immediate: true })
  else window.scrollTo({ top: 0 })
}

/** Back to where a screen was left, instantly: what an app does when you press back. */
export function scrollToPosition(top: number) {
  if (instance) instance.scrollTo(top, { immediate: true })
  else window.scrollTo({ top })
}
