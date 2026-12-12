import { useState, type FormEvent } from "react"
import { Link } from "react-router-dom"

import { Field, FormNotice, IconInput } from "@/components/auth/fields"
import { ArrowRight, Mail } from "@/components/icons"
import { Reveal } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { usePageMeta } from "@/hooks/usePageMeta"
import { apiMessage } from "@/lib/errors"
import { requestPasswordReset } from "@/services/auth.service"

export default function MotDePasseOublie() {
  usePageMeta("Mot de passe oublié — Griote Project")
  const [email, setEmail] = useState("")
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState("")
  const [sent, setSent] = useState(false)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setBusy(true)
    setError("")
    try {
      await requestPasswordReset(email.trim())
      setSent(true)
    } catch (err) {
      setError(apiMessage(err, "L'envoi a échoué. Réessayez dans un instant."))
    } finally {
      setBusy(false)
    }
  }

  if (sent) {
    return (
      <Reveal y={16} className="mx-auto flex w-full max-w-md flex-col items-start gap-5">
        <span className="grid size-14 place-items-center rounded-full bg-gold-soft text-gold-deep">
          <Mail className="size-7" />
        </span>
        <h1 className="text-4xl">Vérifiez votre boîte mail</h1>
        <p className="text-muted-foreground">
          Si un compte existe pour <strong className="text-foreground">{email.trim()}</strong>, un lien vient d'y être envoyé. Il est valable 30 minutes.
        </p>
        <Button asChild variant="outline">
          <Link to="/connexion">Revenir à la connexion</Link>
        </Button>
      </Reveal>
    )
  }

  return (
    <Reveal y={16} className="mx-auto flex w-full max-w-md flex-col gap-7">
      <div className="flex flex-col gap-2">
        <h1 className="text-[2.4rem]">Mot de passe oublié</h1>
        <p className="text-muted-foreground">Indiquez l'adresse de votre compte : nous vous envoyons un lien pour en choisir un nouveau.</p>
      </div>

      <form onSubmit={submit} className="flex flex-col gap-5">
        {error && <FormNotice>{error}</FormNotice>}
        <Field label="Adresse e-mail">
          {(id) => <IconInput id={id} icon={<Mail />} type="email" autoComplete="email" inputMode="email" required value={email} onChange={(event) => setEmail(event.target.value)} />}
        </Field>
        <Button type="submit" size="lg" disabled={busy} className="mt-1 h-12 rounded-full">
          {busy ? "Envoi…" : <>Envoyer le lien <ArrowRight /></>}
        </Button>
      </form>

      <p className="text-center text-sm text-muted-foreground">
        <Link to="/connexion" className="font-semibold text-primary underline-offset-4 hover:underline">
          Revenir à la connexion
        </Link>
      </p>
    </Reveal>
  )
}
