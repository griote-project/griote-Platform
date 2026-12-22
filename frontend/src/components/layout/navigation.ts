import { Bank, Home, Journal, Megaphone, Notes, User } from "@/components/icons"

export interface NavItem {
  to: string
  label: string
  icon: typeof Home
  /** Exact match: the home page must not stay lit on every other page. */
  end?: boolean
}

export const publicNav: NavItem[] = [
  { to: "/", label: "Accueil", icon: Home, end: true },
  { to: "/depots", label: "Mémoires", icon: Journal },
  { to: "/publications", label: "Publications", icon: Notes },
  { to: "/articles", label: "Blog", icon: Notes },
  { to: "/annonces", label: "Annonces", icon: Megaphone },
  { to: "/a-propos", label: "Le projet", icon: Bank },
]

export const accountTab: NavItem = { to: "/mon-compte", label: "Mon espace", icon: User }
export const adminTab: NavItem = { to: "/admin", label: "Administration", icon: Bank }
export const loginTab: NavItem = { to: "/connexion", label: "Connexion", icon: User }

/** Pages that open on a dark photographic band under the menu: the menu is white until it floats. */
export const hasDarkTop = (pathname: string) => pathname === "/" || /^\/(depots|publications|articles|annonces|a-propos)(\/|$)/.test(pathname) || /^\/mon-compte\/?$/.test(pathname)

/** Whether the screen is one level down from a tab, where an Android app shows a back arrow. */
export const isDetailScreen = (pathname: string) => pathname.split("/").filter(Boolean).length > 1

export const parentPath = (pathname: string) => `/${pathname.split("/").filter(Boolean).slice(0, -1).join("/")}`
