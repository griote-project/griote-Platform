import { useRef, useState, type ChangeEvent } from "react"
import { Navigate, useNavigate, useSearchParams } from "react-router-dom"
import { useQuery } from "@tanstack/react-query"
import { m } from "motion/react"
import { toast } from "sonner"

import { useAuth } from "@/auth/useAuth"
import { AccountForm, AccountOverview, ContactPreferences, MyMemoires, SecurityTab } from "@/components/account"
import { AuthorBadges } from "@/components/author/AuthorBadges"
import { SitePhoto } from "@/components/site/SitePhoto"
import { Badge } from "@/components/ui/badge"
import { Camera, LogOut } from "@/components/icons"
import { usePageMeta } from "@/hooks/usePageMeta"
import { assetUrl, initials } from "@/lib/assets"
import { cn } from "@/lib/utils"
import { getMyDepots } from "@/services/depot.service"
import { getProfile, setProfilePicture } from "@/services/user.service"

const tabs = [
  { id: "apercu", label: "Aperçu" },
  { id: "memoires", label: "Mémoires" },
  { id: "profil", label: "Profil" },
  { id: "securite", label: "Sécurité" },
]

const roleLabel = { USER: "Membre", AUTHOR: "Auteur vérifié", ADMIN: "Administrateur" } as const

export default function Account() {
  usePageMeta("Mon espace — Griote Project")
  const { user, logout, refreshUser, isLoading } = useAuth()
  const navigate = useNavigate()
  const [params, setParams] = useSearchParams()
  const picture = useRef<HTMLInputElement>(null)
  const { data: depots = [] } = useQuery({ queryKey: ["my-depots"], queryFn: getMyDepots, enabled: !!user })
  const badges = depots.filter((depot) => depot.status === "PUBLISHED").map((depot) => depot.kind ?? "THESIS")
  const [uploading, setUploading] = useState(false)

  if (isLoading) return null
  if (!user) return <Navigate to="/connexion" replace />

  const active = tabs.some((tab) => tab.id === params.get("onglet")) ? params.get("onglet")! : "apercu"

  const refresh = async () => {
    try {
      localStorage.setItem("user", JSON.stringify(await getProfile()))
      refreshUser()
    } catch {
      /* the session stays as it was */
    }
  }

  const upload = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (!file) return
    const data = new FormData()
    data.append("image", file)
    setUploading(true)
    try {
      await setProfilePicture(data)
      await refresh()
      toast.success("Photo mise à jour.")
    } catch {
      toast.error("La photo n'a pas pu être envoyée.")
    } finally {
      setUploading(false)
      event.target.value = ""
    }
  }

  const leave = async () => {
    await logout()
    navigate("/")
  }

  return (
    <>
      <header className="relative isolate overflow-hidden bg-ink text-white">
        <SitePhoto field="member.photo" dark className="absolute inset-0 -z-10 opacity-50" />
        <div className="absolute inset-0 -z-10 bg-gradient-to-r from-ink/90 via-ink/70 to-ink/40" />
        <div className="pointer-events-none absolute inset-x-0 top-0 -z-10 h-32 bg-gradient-to-b from-ink/75 to-transparent" />
        <div className="mx-auto flex max-w-4xl items-center gap-4 px-5 pt-[4.75rem] pb-4 sm:px-8 lg:pt-[5.75rem]">
          <div className="relative shrink-0">
            <span className="grid size-16 place-items-center overflow-hidden rounded-full bg-white text-xl font-semibold text-ink sm:size-20">
              {user.profile_picture ? <img src={assetUrl(user.profile_picture)} alt="" className="size-full object-cover" /> : initials(user.first_name, user.last_name)}
            </span>
            <button
              type="button"
              onClick={() => picture.current?.click()}
              disabled={uploading}
              aria-label="Changer la photo"
              className="absolute -right-1 -bottom-1 grid size-8 place-items-center rounded-full border border-border bg-card shadow-sm transition-transform active:scale-90"
            >
              <Camera className="size-4" />
            </button>
            <input ref={picture} type="file" accept="image/*" hidden onChange={upload} />
          </div>
          <div className="min-w-0 flex-1">
            <h1 className="flex items-center gap-2 text-2xl sm:text-3xl">
              <span className="truncate">{user.first_name} {user.last_name}</span>
              <AuthorBadges badges={badges} className="text-[0.85em]" />
            </h1>
            <p className="mt-1 flex flex-wrap items-center gap-2 text-sm text-white/70">
              <Badge variant={user.role === "USER" ? "secondary" : "gold"} className="border-0">{roleLabel[user.role]}</Badge>
              <span className="truncate">{user.email}</span>
            </p>
          </div>
          <button onClick={leave} className="hidden items-center gap-2 text-sm text-white/70 transition-colors hover:text-white sm:flex">
            <LogOut className="size-4" /> Déconnexion
          </button>
        </div>
        <div className="mx-auto max-w-4xl px-5 sm:px-8">
          <div role="tablist" className="scrollbar-none -mx-1 flex gap-1 overflow-x-auto">
            {tabs.map((tab) => (
              <button
                key={tab.id}
                role="tab"
                aria-selected={active === tab.id}
                onClick={() => setParams({ onglet: tab.id }, { replace: true })}
                className={cn("relative shrink-0 px-4 py-3 text-[0.95rem] font-medium transition-colors", active === tab.id ? "text-white" : "text-white/60 hover:text-white")}
              >
                {tab.label}
                {active === tab.id && <m.span layoutId="account-tab" className="absolute inset-x-3 bottom-0 h-[3px] rounded-full bg-accent" transition={{ type: "spring", stiffness: 500, damping: 38 }} />}
              </button>
            ))}
          </div>
        </div>
      </header>

      <div className="mx-auto max-w-4xl px-5 py-8 sm:px-8 sm:py-10">
        {active === "apercu" && <AccountOverview user={user} />}
        {active === "memoires" && <MyMemoires />}
        {active === "profil" && (
          <>
            <AccountForm user={user} onProfileUpdate={refresh} />
            <ContactPreferences />
          </>
        )}
        {active === "securite" && <SecurityTab onLogout={leave} />}
      </div>
    </>
  )
}
