import { AdminPageSkeleton } from "@/components/skeletons/ContentSkeletons"
import { useState } from "react"
import { Link, NavLink, useNavigate } from "react-router-dom"
import { MotionConfig, m } from "motion/react"

import { useAuth } from "@/auth/useAuth"
import { Logo } from "@/components/brand/Logo"
import { Photo } from "@/components/media/Photo"
import {
  Activity,
  Bank,
  Dashboard,
  Folder,
  Globe,
  Group,
  Hashtag,
  Journal,
  LogOut,
  MoreHoriz,
  Notes,
  Megaphone,
  ImageIcon,
  Pencil,
} from "@/components/icons"
import { PageTransition } from "@/components/motion/PageTransition"
import { Drawer, DrawerContent, DrawerHeader, DrawerTitle } from "@/components/ui/drawer"
import { assetUrl, initials } from "@/lib/assets"
import { cn } from "@/lib/utils"

interface AdminItem {
  to: string
  label: string
  icon: typeof Dashboard
  end?: boolean
}

const groups: { label: string; items: AdminItem[] }[] = [
  {
    label: "Pilotage",
    items: [
      { to: "/admin", label: "Tableau de bord", icon: Dashboard, end: true },
      { to: "/admin/audience", label: "Audience", icon: Globe },
      { to: "/admin/monitoring", label: "Monitoring", icon: Activity },
    ],
  },
  {
    label: "Contenus",
    items: [
      { to: "/admin/depots", label: "Mémoires", icon: Journal },
      { to: "/admin/articles", label: "Articles", icon: Notes },
      { to: "/admin/announcements", label: "Annonces", icon: Megaphone },
    ],
  },
  {
    label: "Site",
    items: [
      { to: "/admin/site", label: "Site", icon: Pencil },
      { to: "/admin/gallery", label: "Galerie", icon: ImageIcon },
    ],
  },
  {
    label: "Gestion",
    items: [
      { to: "/admin/users", label: "Membres", icon: Group },
      { to: "/admin/categories", label: "Domaines", icon: Folder },
      { to: "/admin/tags", label: "Mots-clés", icon: Hashtag },
    ],
  },
]

const [pilot, contents, site, management] = groups.map((group) => group.items)
const primaryTabs: AdminItem[] = [pilot[0], pilot[1], contents[0], management[0]]
const moreItems: AdminItem[] = [pilot[2], contents[1], contents[2], ...site, management[1], management[2]]

function Sidebar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  return (
    <aside className="fixed inset-y-0 left-0 z-30 hidden w-60 flex-col overflow-hidden bg-ink text-sidebar-foreground lg:flex">
      <Photo slot="dakar" dark className="absolute inset-x-0 bottom-0 h-56 opacity-30" />
      <div className="absolute inset-x-0 bottom-0 h-56 bg-gradient-to-t from-ink via-ink/70 to-ink" />
      <div className="relative flex h-[4.5rem] items-center px-5">
        <Logo inverse />
      </div>
      <nav aria-label="Administration" className="relative flex-1 overflow-y-auto px-3 pb-4">
        {groups.map((group) => (
          <div key={group.label} className="mb-4">
            <p className="px-3 pb-1.5 text-xs font-medium text-white/40">{group.label}</p>
            <ul className="flex flex-col gap-0.5">
              {group.items.map((item) => (
                <li key={item.to}>
                  <NavLink
                    to={item.to}
                    end={item.end}
                    className={({ isActive }) =>
                      cn("relative flex h-10 items-center gap-3 rounded-lg px-3 text-[0.92rem] font-medium transition-colors", isActive ? "text-white" : "text-white/65 hover:bg-white/5 hover:text-white")
                    }
                  >
                    {({ isActive }) => (
                      <>
                        {isActive && <m.span layoutId="admin-nav" className="absolute inset-0 rounded-lg bg-white/10" transition={{ type: "spring", stiffness: 500, damping: 40 }} />}
                        {isActive && <span className="absolute top-2.5 bottom-2.5 left-0 w-[3px] rounded-r-full bg-accent" />}
                        <item.icon className="relative size-5" />
                        <span className="relative">{item.label}</span>
                      </>
                    )}
                  </NavLink>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </nav>
      <div className="relative border-t border-white/10 p-4">
        <div className="flex items-center gap-3">
          <span className="grid size-10 shrink-0 place-items-center overflow-hidden rounded-full bg-accent text-sm font-semibold text-ink">
            {user?.profile_picture ? <img src={assetUrl(user.profile_picture)} alt="" className="size-full object-cover" /> : initials(user?.first_name, user?.last_name)}
          </span>
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-semibold text-white">{user?.first_name} {user?.last_name}</p>
            <Link to="/" className="text-xs text-white/55 transition-colors hover:text-white">Voir le site</Link>
          </div>
          <button
            aria-label="Se déconnecter"
            className="grid size-9 place-items-center rounded-lg text-white/60 transition-colors hover:bg-white/10 hover:text-white"
            onClick={async () => {
              await logout()
              navigate("/")
            }}
          >
            <LogOut className="size-5" />
          </button>
        </div>
      </div>
    </aside>
  )
}

function MobileBar() {
  const [open, setOpen] = useState(false)
  const { logout } = useAuth()
  const navigate = useNavigate()
  return (
    <>
      <nav aria-label="Administration" className="fixed inset-x-0 bottom-0 z-40 border-t border-border bg-white pb-safe lg:hidden">
        <ul className="mx-auto grid max-w-md grid-cols-5 px-2">
          {primaryTabs.map((tab) => (
            <li key={tab.to}>
              <NavLink to={tab.to} end={tab.end} className="relative flex h-16 flex-col items-center justify-center gap-1">
                {({ isActive }) => (
                  <>
                    {isActive && <m.span layoutId="admin-tab" className="absolute top-1.5 h-8 w-14 rounded-full bg-gold-soft" transition={{ type: "spring", stiffness: 480, damping: 36 }} />}
                    <m.span whileTap={{ scale: 0.82 }} className="relative">
                      <tab.icon className={cn("size-6", isActive ? "text-accent" : "text-muted-foreground")} />
                    </m.span>
                    <span className={cn("relative text-[0.66rem] font-semibold", isActive ? "text-accent" : "text-muted-foreground")}>{tab.label}</span>
                  </>
                )}
              </NavLink>
            </li>
          ))}
          <li>
            <button onClick={() => setOpen(true)} className="flex h-16 w-full flex-col items-center justify-center gap-1 text-muted-foreground active:scale-90">
              <MoreHoriz className="size-6" />
              <span className="text-[0.66rem] font-semibold">Plus</span>
            </button>
          </li>
        </ul>
      </nav>
      <Drawer open={open} onOpenChange={setOpen}>
        <DrawerContent>
          <DrawerHeader>
            <DrawerTitle>Plus</DrawerTitle>
          </DrawerHeader>
          <ul className="flex flex-col px-3 pb-6 pb-safe">
            {moreItems.map((item) => (
              <li key={item.to}>
                <Link to={item.to} onClick={() => setOpen(false)} className="flex h-14 items-center gap-4 rounded-xl px-3 text-base font-medium active:bg-secondary">
                  <item.icon className="size-6 text-accent" /> {item.label}
                </Link>
              </li>
            ))}
            <li>
              <Link to="/" onClick={() => setOpen(false)} className="flex h-14 items-center gap-4 rounded-xl px-3 text-base font-medium active:bg-secondary">
                <Bank className="size-6 text-accent" /> Voir le site
              </Link>
            </li>
            <li>
              <button
                className="flex h-14 w-full items-center gap-4 rounded-xl px-3 text-base font-medium text-destructive active:bg-secondary"
                onClick={async () => {
                  setOpen(false)
                  await logout()
                  navigate("/")
                }}
              >
                <LogOut className="size-6" /> Se déconnecter
              </button>
            </li>
          </ul>
        </DrawerContent>
      </Drawer>
    </>
  )
}

export default function AdminLayout() {
  return (
    <MotionConfig reducedMotion="user">
      <div className="min-h-dvh bg-secondary">
        <Sidebar />
        <div className="lg:pl-60">
          <header className="sticky top-0 z-30 flex h-14 items-center justify-between bg-secondary px-4 pt-safe lg:hidden">
            <Logo compact />
            <Link to="/" className="text-sm font-medium text-muted-foreground">Voir le site</Link>
          </header>
          <main className="mx-auto max-w-[90rem] px-3 pt-1 pb-28 sm:px-5 lg:px-6 lg:pt-5 lg:pb-8">
            <PageTransition fallback={<AdminPageSkeleton />} />
          </main>
        </div>
        <MobileBar />
      </div>
    </MotionConfig>
  )
}
