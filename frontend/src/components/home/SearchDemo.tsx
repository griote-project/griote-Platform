import { useEffect, useRef, useState } from "react"
import { AnimatePresence, m, useInView } from "motion/react"

import { Search } from "@/components/icons"
import { BrowserFrame } from "@/components/media/Mockups"
import { ThesisCover } from "@/components/media/ThesisCover"
import { EASE } from "@/components/motion/primitives"
import { cn } from "@/lib/utils"

const query = "mobile money"
const results = [
  { title: "Détection de la fraude au mobile money par apprentissage automatique", meta: "IA · 2024 · UCAD", seed: "5", year: 2024 },
  { title: "Application hors ligne de mobile money pour les zones rurales", meta: "Mobile · 2023 · UCAC", seed: "5", year: 2023 },
  { title: "Sécurité des paiements mobiles par USSD à Abidjan", meta: "Cybersécurité · 2022 · UFHB", seed: "2", year: 2022 },
]
const chips = ["Web et mobile", "IA", "Cybersécurité"]

/** The search as a reader lives it: a query is typed, the filters answer, the theses arrive. Plays while it is on screen. */
export function SearchDemo() {
  const ref = useRef<HTMLDivElement>(null)
  const inView = useInView(ref, { amount: 0.4 })
  const [typed, setTyped] = useState(0)
  const [shown, setShown] = useState(0)
  const [chip, setChip] = useState(-1)

  useEffect(() => {
    if (!inView) return
    let cancelled = false
    const wait = (ms: number) => new Promise((resolve) => window.setTimeout(resolve, ms))
    ;(async () => {
      while (!cancelled) {
        setTyped(0)
        setShown(0)
        setChip(-1)
        await wait(700)
        for (let i = 1; i <= query.length && !cancelled; i++) {
          setTyped(i)
          await wait(95)
        }
        await wait(300)
        setChip(0)
        await wait(450)
        for (let i = 1; i <= results.length && !cancelled; i++) {
          setShown(i)
          await wait(380)
        }
        setChip(2)
        await wait(3200)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [inView])

  return (
    <div ref={ref}>
      <BrowserFrame url="griote-project.lescracks.com/depots">
        <div className="@container flex flex-col gap-[2.4cqw] p-[4cqw]">
          <div className="flex h-[8.6cqw] items-center gap-[2cqw] rounded-full border border-input px-[3cqw] text-[max(3.1cqw,0.8125rem)]">
            <Search className="size-[3.8cqw] text-muted-foreground" />
            <span>
              {query.slice(0, typed)}
              <m.i animate={{ opacity: [1, 0, 1] }} transition={{ duration: 1, repeat: Infinity }} className="ml-px inline-block h-[3.4cqw] w-px translate-y-[0.5cqw] bg-ink" />
            </span>
          </div>
          <div className="flex gap-[1.6cqw]">
            {chips.map((label, index) => (
              <m.span
                key={label}
                animate={{ backgroundColor: index === chip ? "#111318" : "#f4f3f0", color: index === chip ? "#ffffff" : "#111318", scale: index === chip ? [1, 1.08, 1] : 1 }}
                transition={{ duration: 0.4, ease: EASE }}
                className="rounded-full px-[2.6cqw] py-[1cqw] text-[max(2.5cqw,0.75rem)] font-medium"
              >
                {label}
              </m.span>
            ))}
          </div>
          <div className="flex min-h-[40cqw] flex-col">
            <AnimatePresence>
              {results.slice(0, shown).map((item) => (
                <m.div
                  key={item.title}
                  layout
                  initial={{ opacity: 0, y: 18, scale: 0.97 }}
                  animate={{ opacity: 1, y: 0, scale: 1 }}
                  exit={{ opacity: 0 }}
                  transition={{ duration: 0.55, ease: EASE }}
                  className={cn("flex items-center gap-[3cqw] border-b border-border py-[2cqw]")}
                >
                  <div className="w-[8.5cqw] shrink-0">
                    <ThesisCover title={item.title} year={item.year} seed={item.seed} className="shadow-none" />
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-[max(3.1cqw,0.8125rem)] font-semibold">{item.title}</p>
                    <p className="text-[max(2.6cqw,0.75rem)] text-muted-foreground">{item.meta}</p>
                  </div>
                </m.div>
              ))}
            </AnimatePresence>
          </div>
        </div>
      </BrowserFrame>
    </div>
  )
}
