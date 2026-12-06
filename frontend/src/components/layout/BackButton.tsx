import { useLocation, useNavigate } from "react-router-dom"

import { ArrowLeft } from "@/components/icons"
import { Button } from "@/components/ui/button"

import { parentPath } from "./navigation"

export function BackButton({ className }: { className?: string }) {
  const navigate = useNavigate()
  const { pathname } = useLocation()

  const back = () => {
    // A page opened from a link has nothing behind it: go to its parent instead of leaving the site.
    if (window.history.state?.idx > 0) navigate(-1)
    else navigate(parentPath(pathname), { replace: true })
  }

  return (
    <Button variant="ghost" size="icon" onClick={back} aria-label="Retour" className={className}>
      <ArrowLeft className="size-5" />
    </Button>
  )
}
