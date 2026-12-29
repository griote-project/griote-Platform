// src/routes/PublicRoutes.tsx
import { lazy } from "react"
import { Routes, Route, Navigate, useLocation } from "react-router-dom"
import { useAuth } from "@/auth/useAuth"
import { EDIT_MODE } from "@/lib/site/content"
import MainLayout from "@/components/layout/PublicLayout"
import AuthLayout from "@/components/layout/AuthLayout"

import Home from "@/pages/home"

// The landing page is what most visitors open first, so it ships with the shell; every other
// page is fetched when someone goes there.
const ExploreDepots = lazy(() => import("@/pages/depots/ExploreDepots"))
const DepotDetail = lazy(() => import("@/pages/depots/DepotDetail"))
const DepotReader = lazy(() => import("@/pages/depots/DepotReader"))
const AuthorPage = lazy(() => import("@/pages/auteurs/AuthorPage"))
const Annonces = lazy(() => import("@/pages/annonces/Annonces"))
const AnnouncementDetail = lazy(() => import("@/pages/annonces/AnnouncementDetail"))
const Articles = lazy(() => import("@/pages/articles/Articles"))
const ArticleDetail = lazy(() => import("@/pages/articles/ArticleDetail"))
const Connexion = lazy(() => import("@/pages/auth/Connexion"))
const Inscription = lazy(() => import("@/pages/auth/Inscription"))
const VerifyEmail = lazy(() => import("@/pages/auth/VerifyEmail"))
const MotDePasseOublie = lazy(() => import("@/pages/auth/MotDePasseOublie"))
const NouveauMotDePasse = lazy(() => import("@/pages/auth/NouveauMotDePasse"))
const APropos = lazy(() => import("@/pages/a-propos/APropos"))
const ExecutiveBoard = lazy(() => import("@/pages/a-propos/ExecutiveBoard"))
const Cgu = lazy(() => import("@/pages/legal/Cgu"))
const Confidentialite = lazy(() => import("@/pages/legal/Confidentialite"))
const Securite = lazy(() => import("@/pages/legal/Securite"))
const MentionsLegales = lazy(() => import("@/pages/legal/MentionsLegales"))
const NotFound = lazy(() => import("@/pages/common/NotFound"))

/** Someone who has just signed in goes back to the page that asked them to. */
function AfterSignIn({ home }: { home: string }) {
  const from = (useLocation().state as { from?: { pathname?: string } } | null)?.from?.pathname
  return <Navigate to={from ?? home} replace />
}

export default function PublicRoutes() {
  const { isAuthenticated, isLoading, user } = useAuth()

  if (isLoading) return null
  // The preview of the back office shows the sign-in pages to the admin who edits them.
  const signedIn = isAuthenticated && !EDIT_MODE
  const home = user?.role === "ADMIN" ? "/admin" : "/mon-compte"

  return (
    <Routes>
      {/* ── Auth pages (no header/footer) ── */}
      <Route element={<AuthLayout />}>
        <Route
          path="/connexion"
          element={signedIn ? <AfterSignIn home={home} /> : <Connexion />}
        />
        <Route
          path="/inscription"
          element={signedIn ? <Navigate to={home} replace /> : <Inscription />}
        />
        <Route
          path="/mot-de-passe-oublie"
          element={signedIn ? <Navigate to={home} replace /> : <MotDePasseOublie />}
        />
        {/* The path is the one written in the reset email, signed in or not. */}
        <Route path="/reset-password" element={<NouveauMotDePasse />} />
        <Route path="/verify-email" element={<VerifyEmail />} />
      </Route>

      {/* ── Reading, full screen ── */}
      <Route path="/depots/:id/lire" element={<DepotReader />} />
      <Route path="/depots/:id/lire/:documentId" element={<DepotReader />} />

      {/* ── Public pages (with header/footer) ── */}
      <Route element={<MainLayout />}>

        {/* Landing — accessible to everyone */}
        <Route path="/" element={<Home />} />

        {/* Listing pages — public */}
        <Route path="/depots"   element={<ExploreDepots />} />
        <Route path="/publications" element={<ExploreDepots kind="PUBLICATION" />} />
        <Route path="/articles" element={<Articles />} />
        <Route path="/annonces" element={<Annonces />} />

        {/* Detail pages — public: the description of a thesis is open, its full text is for members */}
        <Route path="/depots/:id" element={<DepotDetail />} />
        <Route path="/auteurs/:id" element={<AuthorPage />} />
        <Route path="/articles/:id" element={<ArticleDetail />} />
        <Route path="/annonces/:id" element={<AnnouncementDetail />} />

        {/* Other public routes */}
        <Route path="/a-propos"                   element={<APropos />} />
        <Route path="/a-propos/bureau-executif"   element={<ExecutiveBoard />} />
        <Route path="/a-propos/contributeurs"     element={<Navigate to="/a-propos/bureau-executif" replace />} />
        <Route path="/cgu"                        element={<Cgu />} />
        <Route path="/confidentialite"            element={<Confidentialite />} />
        <Route path="/securite"                   element={<Securite />} />
        <Route path="/mentions-legales"           element={<MentionsLegales />} />
        <Route path="*" element={<NotFound />} />

      </Route>
    </Routes>
  )
}
