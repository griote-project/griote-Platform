interface Scenes {
  gsap: typeof import("gsap").gsap
  ScrollTrigger: typeof import("gsap/ScrollTrigger").ScrollTrigger
}

let loading: Promise<Scenes> | undefined

/**
 * GSAP and its scroll plugin, fetched the first time a scene needs them: they are the heaviest
 * part of the landing page and nothing is drawn with them before the first paint.
 */
export function loadGsap(): Promise<Scenes> {
  loading ??= Promise.all([import("gsap"), import("gsap/ScrollTrigger")]).then(([core, scroll]) => {
    core.gsap.registerPlugin(scroll.ScrollTrigger)
    return { gsap: core.gsap, ScrollTrigger: scroll.ScrollTrigger }
  })
  return loading
}
