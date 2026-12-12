import { useState, type FormEvent } from "react"
import { Link, useSearchParams } from "react-router-dom"

import { useAuth } from "@/auth/useAuth"
import { Field, FormNotice, PasswordInput, PasswordStrength } from "@/components/auth/fields"
import { ArrowRight, Check, Xmark } from "@/components/icons"
import { Reveal } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { usePageMeta } from "@/hooks/usePageMeta"
import { apiMessage } from "@/lib/errors"
import { PASSWORD_HINT, passwordProblem } from "@/lib/password"
import { resetPassword } from "@/services/auth.service"

/** Where the link of the reset email lands: it carries the one-time token. */
export default function NouveauMotDePasse() {
  usePageMeta("Nouveau mot de passe — Griote Project")
  const [params] = useSearchParams()
  const token = params.get("token")
  const { isAuthenticated, logout } = useAuth()
  const [password, setPassword] = useState("")
  const [confirm, setConfirm] = useState("")
  const [errors, setErrors] = useState<{ password?: string; confirm?: string }>({})
  const [notice, setNotice] = useState("")
  const [busy, setBusy] = useState(false)
  const [done, setDone] = useState(false)

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!token) return
    const next = {
      password: passwordProblem(password),
      confirm: password === confirm ? undefined : "Les mots de passe ne correspondent pas.",
    }
    setErrors(next)
    setNotice("")
    if (next.password || next.confirm) return

    setBusy(true)
    try {
      await resetPassword(token, password)
      setDone(true)
      // The API has closed every session of the account, this browser's included.
      if (isAuthenticated) await logout()
    } catch (err) {
      setNotice(apiMessage(err, "Le mot de passe n'a pas pu être changé. Réessayez dans un instant."))
    } finally {
      setBusy(false)
    }
  }

  if (done) {
    return (
      <Reveal y={16} className="mx-auto flex w-full max-w-md flex-col items-start gap-5">
        <span className="grid size-14 place-items-center rounded-full bg-success/15 text-success">
          <Check className="size-7" />
        </span>
        <h1 className="text-4xl">Mot de passe changé</h1>
        <p className="text-muted-foreground">Connectez-vous avec votre nouveau mot de passe.</p>
        <Button asChild>
          <Link to="/connexion">Se connecter</Link>
        </Button>
      </Reveal>
    )
  }

  if (!token) {
    return (
      <Reveal y={16} className="mx-auto flex w-full max-w-md flex-col items-start gap-5">
        <span className="grid size-14 place-items-center rounded-full bg-destructive/10 text-destructive">
          <Xmark className="size-7" />
        </span>
        <h1 className="text-4xl">Lien incomplet</h1>
        <p className="text-muted-foreground">Ouvrez-le de nouveau depuis votre e-mail, ou demandez-en un autre.</p>
        <Button asChild variant="outline">
          <Link to="/mot-de-passe-oublie">Demander un nouveau lien</Link>
        </Button>
      </Reveal>
    )
  }

  return (
    <Reveal y={16} className="mx-auto flex w-full max-w-md flex-col gap-7">
      <div className="flex flex-col gap-2">
        <h1 className="text-[2.4rem]">Nouveau mot de passe</h1>
        <p className="text-muted-foreground">{PASSWORD_HINT}</p>
      </div>

      <form onSubmit={submit} className="flex flex-col gap-5" noValidate>
        {notice && (
          <FormNotice>
            {notice}
            <Link to="/mot-de-passe-oublie" className="mt-1 block font-semibold underline underline-offset-4">
              Demander un nouveau lien
            </Link>
          </FormNotice>
        )}
        <Field label="Nouveau mot de passe" error={errors.password}>
          {(id) => <PasswordInput id={id} autoComplete="new-password" required value={password} onChange={(event) => setPassword(event.target.value)} />}
        </Field>
        <Field label="Confirmer" error={errors.confirm}>
          {(id) => <PasswordInput id={id} autoComplete="new-password" required value={confirm} onChange={(event) => setConfirm(event.target.value)} />}
        </Field>
        <PasswordStrength value={password} />
        <Button type="submit" size="lg" disabled={busy} className="h-12 rounded-full">
          {busy ? "Enregistrement…" : <>Changer le mot de passe <ArrowRight /></>}
        </Button>
      </form>
    </Reveal>
  )
}
