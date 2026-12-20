import { MotionConfig } from "motion/react"
import { useLocation } from "react-router-dom"

import { PageTransition } from "@/components/motion/PageTransition"
import { cn } from "@/lib/utils"
import { SmoothScroll } from "@/components/motion/SmoothScroll"
import { InstallBanner } from "@/components/site/InstallBanner"
import { SiteNotice } from "@/components/site/SiteNotice"

import { hasDarkTop } from "./navigation"
import { SiteFooter } from "./SiteFooter"
import { SiteHeader } from "./SiteHeader"
import { TabBar } from "./TabBar"

export default function PublicLayout() {
  // Pages with a photographic band run under the menu; every other page starts below it.
  const underMenu = hasDarkTop(useLocation().pathname)
  return (
    <MotionConfig reducedMotion="user">
      <SmoothScroll />
      <div className="flex min-h-dvh flex-col">
        <SiteHeader />
        <main className={cn("flex-1 pb-20 lg:pb-0", !underMenu && "pt-16 lg:pt-[4.5rem]")}>
          <PageTransition />
        </main>
        <SiteFooter />
        <TabBar />
        <SiteNotice />
        <InstallBanner />
      </div>
    </MotionConfig>
  )
}
