import { Link } from "react-router-dom"

import { Logo } from "@/components/brand/Logo"
import { Facebook, Instagram, Linkedin, Mail, Tiktok, Whatsapp, XSocial, Youtube } from "@/components/icons"
import { editable } from "@/lib/site/editable"
import { useSite } from "@/lib/site/content"
import { SOCIAL_NETWORKS } from "@/lib/site/fields"
import { legalPages } from "@/pages/legal/pages"

const columns = [
  {
    title: "Explorer",
    links: [
      { to: "/depots", label: "Mémoires" },
      { to: "/publications", label: "Publications" },
      { to: "/articles", label: "Blog" },
      { to: "/annonces", label: "Annonces" },
    ],
  },
  {
    title: "Le projet",
    links: [
      { to: "/a-propos", label: "À propos" },
      { to: "/a-propos/bureau-executif", label: "Bureau exécutif" },
      
    ],
  },
  {
    title: "Participer",
    links: [
      { to: "/inscription", label: "Créer un compte" },
      { to: "/mon-compte/depot-creation", label: "Déposer un mémoire" },
      { to: "/connexion", label: "Se connecter" },
    ],
  },
]

const socialIcons = { linkedin: Linkedin, facebook: Facebook, youtube: Youtube, instagram: Instagram, x: XSocial, tiktok: Tiktok, whatsapp: Whatsapp }

const round = "grid size-10 place-items-center rounded-full border border-white/15 transition-colors hover:border-accent hover:text-accent"

export function SiteFooter() {
  const t = useSite()
  const networks = SOCIAL_NETWORKS.map(({ id, label }) => ({ key: `social.${id}.url`, label, href: t(`social.${id}.url`), icon: socialIcons[id] }))
    .filter((network) => /^https?:\/\//.test(network.href))
  const email = t("footer.contact.email")
  return (
    <footer className="mt-0 bg-ink text-white/80">
      <div className="mx-auto max-w-7xl px-4 pb-32 pt-14 sm:px-6 lg:px-10 lg:pb-12">
        <div className="grid gap-12 lg:grid-cols-[1.4fr_2fr]">
          <div className="space-y-5">
            <Logo inverse />
            <p {...editable("footer.tagline")} className="max-w-sm text-[0.95rem] leading-relaxed text-white/65">
              {t("footer.tagline")}
            </p>
            <div className="flex flex-wrap items-center gap-2">
              {networks.map(({ key, icon: Icon, label, href }) => (
                <a key={key} {...editable(key)} href={href} aria-label={label} target="_blank" rel="noreferrer" className={round}>
                  <Icon className="size-[1.15rem]" />
                </a>
              ))}
              {email && (
                <a {...editable("footer.contact.email")} href={`mailto:${email}`} aria-label="Écrire à l'équipe" className={round}>
                  <Mail className="size-[1.15rem]" />
                </a>
              )}
            </div>
          </div>

          <div className="grid grid-cols-2 gap-8 sm:grid-cols-3">
            {columns.map((column) => (
              <div key={column.title}>
                <h3 className="font-sans text-xs font-semibold uppercase tracking-[0.2em] text-accent">{column.title}</h3>
                <ul className="mt-4 space-y-3">
                  {column.links.map((link) => (
                    <li key={link.to}>
                      <Link to={link.to} className="text-[0.95rem] text-white/70 transition-colors hover:text-white">
                        {link.label}
                      </Link>
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </div>
        </div>

        <div className="mt-14 flex flex-col gap-2 border-t border-white/10 pt-6 text-sm text-white/50 sm:flex-row sm:justify-between">
          <p>© {new Date().getFullYear()} Griote Project</p>
          <ul className="flex flex-wrap gap-x-5 gap-y-1">
            {legalPages.map((page) => (
              <li key={page.to}>
                <Link to={page.to} className="transition-colors hover:text-white">
                  {page.label}
                </Link>
              </li>
            ))}
          </ul>
          <p {...editable("footer.motto")}>{t("footer.motto")}</p>
        </div>
      </div>
    </footer>
  )
}
