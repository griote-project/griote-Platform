/**
 * The wave a finger leaves on a button or a tab, as on Android: it spreads from the touch point and
 * is clipped to the shape of the element. Only for touch screens, and only where an element asks
 * for it with data-ripple.
 */
export function installRipple() {
  if (!window.matchMedia("(pointer: coarse)").matches) return

  document.addEventListener(
    "pointerdown",
    (event) => {
      const target = (event.target as Element | null)?.closest<HTMLElement>("[data-ripple]")
      if (!target || target.matches(":disabled, [aria-disabled='true']")) return

      let host = target.querySelector<HTMLElement>(":scope > .ripple-host")
      if (!host) {
        if (getComputedStyle(target).position === "static") target.style.position = "relative"
        host = document.createElement("span")
        host.className = "ripple-host"
        host.setAttribute("aria-hidden", "true")
        target.append(host)
      }

      const box = target.getBoundingClientRect()
      const size = Math.hypot(box.width, box.height) * 2
      const wave = document.createElement("span")
      wave.className = "ripple"
      wave.style.width = wave.style.height = `${size}px`
      wave.style.left = `${event.clientX - box.left - size / 2}px`
      wave.style.top = `${event.clientY - box.top - size / 2}px`
      host.append(wave)
      wave.addEventListener("animationend", () => wave.remove(), { once: true })
    },
    { passive: true },
  )
}

/** A short tick under the finger where the phone can give one. */
export function tick() {
  if ("vibrate" in navigator) navigator.vibrate(8)
}
