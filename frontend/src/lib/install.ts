import { useSyncExternalStore } from "react"

/** The event Chrome and Edge on Android fire when the site can be installed; Safari never does. */
interface InstallEvent extends Event {
  prompt: () => Promise<void>
  userChoice: Promise<{ outcome: "accepted" | "dismissed" }>
}

const SNOOZE = "griote.install.snoozedUntil"
const INSTALLED = "griote.install.done"
const SNOOZE_DAYS = 14

let deferred: InstallEvent | null = null
const listeners = new Set<() => void>()
const emit = () => listeners.forEach((listener) => listener())

/** Called once at startup: the browser fires the event early, before any component exists to listen. */
export function captureInstallPrompt() {
  window.addEventListener("beforeinstallprompt", (event) => {
    event.preventDefault()
    deferred = event as InstallEvent
    emit()
  })
  window.addEventListener("appinstalled", () => {
    deferred = null
    localStorage.setItem(INSTALLED, "1")
    emit()
  })
}

export function registerWorker() {
  if (!("serviceWorker" in navigator)) return
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("/sw.js").catch(() => {})
  })
}

export function isStandalone() {
  return window.matchMedia("(display-mode: standalone)").matches || (navigator as Navigator & { standalone?: boolean }).standalone === true
}

export function isIosSafari() {
  const ua = navigator.userAgent
  const ios = /iPhone|iPad|iPod/.test(ua) || (ua.includes("Macintosh") && navigator.maxTouchPoints > 1)
  // Other iOS browsers cannot add to the home screen on older systems, and Safari is the one that explains it.
  return ios && /Safari/.test(ua) && !/CriOS|FxiOS|EdgiOS|OPiOS/.test(ua)
}

export function isPhone() {
  return window.matchMedia("(max-width: 1023px) and (pointer: coarse)").matches
}

export function snoozeInstall() {
  localStorage.setItem(SNOOZE, String(Date.now() + SNOOZE_DAYS * 86_400_000))
  emit()
}

export function installSnoozed() {
  if (localStorage.getItem(INSTALLED) === "1") return true
  return Number(localStorage.getItem(SNOOZE) ?? 0) > Date.now()
}

export type InstallMode = "prompt" | "ios" | null

/** Installs straight away when the browser allows it; the promise tells whether the visitor accepted. */
export async function install(): Promise<boolean> {
  if (!deferred) return false
  const event = deferred
  deferred = null
  emit()
  await event.prompt()
  const { outcome } = await event.userChoice
  if (outcome === "accepted") localStorage.setItem(INSTALLED, "1")
  else snoozeInstall()
  return outcome === "accepted"
}

function mode(): InstallMode {
  if (isStandalone() || installSnoozed() || !isPhone()) return null
  if (deferred) return "prompt"
  return isIosSafari() ? "ios" : null
}

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => void listeners.delete(listener)
}

/** How the app can be installed on this device right now: a one-tap prompt, iOS steps, or not at all. */
export function useInstallMode(): InstallMode {
  return useSyncExternalStore(subscribe, mode, () => null)
}
