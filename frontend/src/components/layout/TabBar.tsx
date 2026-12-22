import { m } from "motion/react"
import { NavLink } from "react-router-dom"

import { useAuth } from "@/auth/useAuth"
import { tick } from "@/lib/ripple"
import { cn } from "@/lib/utils"

import { accountTab, adminTab, loginTab, publicNav, type NavItem } from "./navigation"

/** On a phone the site navigates like an app: a bar of five tabs under the thumb. */
export function TabBar() {
  const { isAuthenticated, user } = useAuth()
  const tabs: NavItem[] = [...publicNav.filter((item) => item.to !== "/a-propos" && item.to !== "/publications"), isAuthenticated ? (user?.role === "ADMIN" ? adminTab : accountTab) : loginTab]

  return (
    <nav
      aria-label="Navigation principale"
      className="fixed inset-x-0 bottom-0 z-40 border-t border-border bg-background pb-safe lg:hidden"
    >
      <ul className="mx-auto grid max-w-md grid-cols-5 px-2">
        {tabs.map((tab) => (
          <li key={tab.to}>
            <NavLink to={tab.to} end={tab.end} onClick={tick} data-ripple="" className="relative flex h-16 flex-col items-center justify-center gap-1 rounded-2xl">
              {({ isActive }) => (
                <>
                  {isActive && (
                    <m.span
                      layoutId="tab-pill"
                      className="absolute top-1.5 h-8 w-14 rounded-full bg-blue-soft"
                      transition={{ type: "spring", stiffness: 480, damping: 36 }}
                    />
                  )}
                  <m.span whileTap={{ scale: 0.82 }} transition={{ type: "spring", stiffness: 600, damping: 22 }} className="relative">
                    <tab.icon className={cn("size-6 transition-colors", isActive ? "text-primary" : "text-muted-foreground")} strokeWidth={isActive ? 2 : 1.5} />
                  </m.span>
                  <span className={cn("relative text-[0.66rem] font-semibold tracking-wide transition-colors", isActive ? "text-primary" : "text-muted-foreground")}>
                    {tab.label}
                  </span>
                </>
              )}
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  )
}
