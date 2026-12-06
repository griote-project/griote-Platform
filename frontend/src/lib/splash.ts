import { EDIT_MODE } from "@/lib/site/content"

const SEEN = "griote.splash"
// Long enough for the mark to be forged once, from the first paint of the page.
const FORGE_MS = 1900

const wait = (ms: number) => new Promise<void>((resolve) => window.setTimeout(resolve, ms))

function seenThisSession() {
  try {
    return sessionStorage.getItem(SEEN) === "1"
  } catch {
    return false
  }
}

/**
 * Takes away the splash written in index.html. The first visit of a session lets the animation play
 * out; a reload goes as soon as the app is ready. The preview of the back office never shows it.
 */
export function dismissSplash() {
  const splash = document.getElementById("splash")
  if (!splash) return
  if (EDIT_MODE) {
    splash.remove()
    return
  }
  const delay = seenThisSession() ? 0 : Math.max(0, FORGE_MS - performance.now())
  void Promise.all([document.fonts?.ready, wait(delay)]).then(() => {
    splash.classList.add("is-done")
    try {
      sessionStorage.setItem(SEEN, "1")
    } catch {
      // Private browsing: the animation simply plays again next time.
    }
    window.setTimeout(() => splash.remove(), 1300)
  })
}
