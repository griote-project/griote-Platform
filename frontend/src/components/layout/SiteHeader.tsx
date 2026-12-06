import { useState } from "react"
import { m, useMotionValueEvent, useScroll } from "motion/react"
import { Link, NavLink, useLocation } from "react-router-dom"

import { useAuth } from "@/auth/useAuth"
import { Logo } from "@/components/brand/Logo"
import { Search } from "@/components/icons"
import { Magnetic } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { cn } from "@/lib/utils"

import { BackButton } from "./BackButton"
import { CommandMenu } from "./CommandMenu"
import { hasDarkTop, isDetailScreen, publicNav } from "./navigation"
import { UserMenu } from "./UserMenu"

export function SiteHeader() {
  const { isAuthenticated, user } = useAuth()
  const { pathname } = useLocation()
  const { scrollY } = useScroll()
  const [scrolled, setScrolled] = useState(false)
  const [searching, setSearching] = useState(false)

  useMotionValueEvent(scrollY, "change", (value) => setScrolled(value > 24))

  // These pages open on a photograph: until the menu floats, its words are white.
  const light = hasDarkTop(pathname) && !scrolled

  return (
    <>
      <header className={cn("pointer-events-none fixed inset-x-0 top-0 z-40 pt-safe transition-[padding] duration-500 ease-out-expo", scrolled ? "px-3 sm:px-4" : "px-0")}>
        <div
          className={cn(
            "pointer-events-auto mx-auto flex w-full items-center justify-between gap-6 transition-[max-width,margin,height,padding,background-color,border-color,box-shadow,border-radius] duration-500 ease-out-expo",
            scrolled
              ? "mt-3 h-14 max-w-5xl rounded-full border border-border bg-background pr-2.5 pl-5 shadow-[0_18px_44px_-20px_rgba(17,19,24,0.4)]"
              : "mt-0 h-16 max-w-7xl rounded-none border border-transparent bg-transparent px-4 sm:px-6 lg:h-[4.5rem] lg:px-10",
          )}
        >
          <div className="flex items-center gap-1">
            {isDetailScreen(pathname) && <BackButton className={cn("-ml-3 lg:hidden", light && "text-white hover:bg-white/15 hover:text-white")} />}
            <Logo inverse={light} />
          </div>

          <nav aria-label="Navigation principale" className="hidden items-center gap-1 lg:flex">
            {publicNav
              .filter((item) => item.to !== "/")
              .map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  className={({ isActive }) =>
                    cn(
                      "relative rounded-md px-3.5 py-2 text-[0.92rem] font-medium transition-colors",
                      light ? (isActive ? "text-white" : "text-white/80 hover:text-white") : isActive ? "text-primary" : "text-foreground/75 hover:text-foreground",
                    )
                  }
                >
                  {({ isActive }) => (
                    <>
                      {item.label}
                      {isActive && (
                        <m.span
                          layoutId="nav-underline"
                          className="absolute inset-x-3.5 -bottom-0.5 h-0.5 rounded-full bg-accent"
                          transition={{ type: "spring", stiffness: 500, damping: 38 }}
                        />
                      )}
                    </>
                  )}
                </NavLink>
              ))}
          </nav>

          <div className="flex items-center gap-2">
            <Button variant="ghost" size="icon" onClick={() => setSearching(true)} aria-label="Rechercher" className={cn(light && "text-white hover:bg-white/15 hover:text-white")}>
              <Search className="size-5" />
            </Button>
            {isAuthenticated ? (
              <>
                <Button asChild variant="accent" className="hidden rounded-full sm:inline-flex">
                  {user?.role === "ADMIN" ? <Link to="/admin">Administration</Link> : <Link to="/mon-compte/depot-creation">Déposer un mémoire</Link>}
                </Button>
                <UserMenu />
              </>
            ) : (
              <>
                <Button asChild variant="ghost" className={cn("hidden rounded-full sm:inline-flex", light && "text-white hover:bg-white/15 hover:text-white")}>
                  <Link to="/connexion">Se connecter</Link>
                </Button>
                <Magnetic className="hidden sm:inline-block">
                  <Button asChild className={cn("rounded-full", light && "bg-white text-ink hover:bg-white/90")}>
                    <Link to="/inscription">Rejoindre</Link>
                  </Button>
                </Magnetic>
              </>
            )}
          </div>
        </div>
      </header>
      <CommandMenu open={searching} onOpenChange={setSearching} />
    </>
  )
}
