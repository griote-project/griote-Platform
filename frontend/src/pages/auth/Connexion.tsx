import { useState, type FormEvent } from "react"
import { Link, useLocation, useNavigate } from "react-router-dom"
import { toast } from "sonner"

import { useAuth } from "@/auth/useAuth"
import { Field, FormNotice, IconInput, PasswordInput } from "@/components/auth/fields"
import { ArrowRight, Mail } from "@/components/icons"
import { Reveal } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { usePageMeta } from "@/hooks/usePageMeta"
import { apiCode, apiMessage } from "@/lib/errors"
import { resendVerificationEmail } from "@/services/auth.service"

export default function Connexion() {
  usePageMeta("Connexion — Griote Project")
  const [email, setEmail] = useState("")
  const [password, setPassword] = useState("")
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState("")
  const [unverified, setUnverified] = useState(false)
  const navigate = useNavigate()
  const location = useLocation()
  const { login } = useAuth()
  const from = (location.state as { from?: { pathname?: string } } | null)?.from?.pathname

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setError("")
    setUnverified(false)
    try {
      const response = await login(email, password)
      navigate(from ?? (response.user?.role === "ADMIN" ? "/admin" : "/mon-compte"), { replace: true })
    } catch (err) {
      setUnverified(apiCode(err) === "EMAIL_NOT_VERIFIED")
      setError(apiMessage(err, "Connexion impossible. Vérifiez votre e-mail et votre mot de passe."))
    } finally {
      setBusy(false)
    }
  }

  const resend = async () => {
    try {
      await resendVerificationEmail(email)
      toast.success("E-mail de vérification envoyé.")
    } catch {
      toast.error("L'envoi a échoué. Réessayez dans un instant.")
    }
  }

  return (
    <Reveal y={16} className="mx-auto flex w-full max-w-md flex-col gap-7">
      <div className="flex flex-col gap-2">
        <h1 className="text-[2.4rem]">Bon retour</h1>
        <p className="text-muted-foreground">Connectez-vous pour lire les textes intégraux et suivre vos dépôts.</p>
      </div>

      <form onSubmit={submit} className="flex flex-col gap-5" noValidate>
        {error && (
          <FormNotice>
            {error}
            {unverified && (
              <button type="button" onClick={resend} className="mt-1 block font-semibold underline underline-offset-4">
                Renvoyer l'e-mail de vérification
              </button>
            )}
          </FormNotice>
        )}
        <Field label="Adresse e-mail">
          {(id) => <IconInput id={id} icon={<Mail />} type="email" autoComplete="email" inputMode="email" required value={email} onChange={(event) => setEmail(event.target.value)} />}
        </Field>
        <Field label="Mot de passe">
          {(id) => <PasswordInput id={id} autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} />}
        </Field>
        <Link to="/mot-de-passe-oublie" className="-mt-2 self-end text-sm font-medium text-primary underline-offset-4 hover:underline">
          Mot de passe oublié ?
        </Link>
        <Button type="submit" size="lg" disabled={busy} className="mt-1 h-12 rounded-full">
          {busy ? "Connexion…" : <>Se connecter <ArrowRight /></>}
        </Button>
      </form>

      <p className="text-center text-sm text-muted-foreground">
        Pas encore de compte ?{" "}
        <Link to="/inscription" className="font-semibold text-primary underline-offset-4 hover:underline">
          Créer un compte
        </Link>
      </p>
    </Reveal>
  )
}
