import { Link } from "react-router-dom"
import { m } from "motion/react"

import { EASE } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { usePageMeta } from "@/hooks/usePageMeta"

export default function NotFound() {
  usePageMeta("Page introuvable — Griote Project")
  return (
    <div className="mx-auto flex min-h-[70dvh] max-w-xl flex-col items-center justify-center gap-6 px-5 text-center">
      <svg viewBox="0 0 120 120" fill="none" className="size-28 text-accent" aria-hidden>
        <m.path
          d="M10 110V10h100v80H30V30h60v40H50V50h20"
          stroke="currentColor"
          strokeWidth="5"
          strokeLinecap="square"
          initial={{ pathLength: 0 }}
          animate={{ pathLength: 1 }}
          transition={{ duration: 1.8, ease: EASE }}
        />
      </svg>
      <h1 className="text-5xl">Page introuvable</h1>
      <p className="text-muted-foreground">Le lien est peut-être ancien. Retournez à l'accueil ou cherchez un mémoire.</p>
      <div className="flex gap-3">
        <Button asChild>
          <Link to="/">Accueil</Link>
        </Button>
        <Button asChild variant="outline">
          <Link to="/depots">Mémoires</Link>
        </Button>
      </div>
    </div>
  )
}
