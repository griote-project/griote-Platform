import { useState, type FormEvent } from "react"
import { Link } from "react-router-dom"

import { useAuth } from "@/auth/useAuth"
import { authControl, Field, FormNotice, IconInput, PasswordInput, PasswordStrength } from "@/components/auth/fields"
import { ArrowRight, Globe, Mail, User } from "@/components/icons"
import { Reveal } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { Checkbox } from "@/components/ui/checkbox"
import { cn } from "@/lib/utils"
import { usePageMeta } from "@/hooks/usePageMeta"
import { apiDetails, apiMessage } from "@/lib/errors"
import { AFRICAN_COUNTRY_CODES, COUNTRIES } from "@/lib/countries"
import { PASSWORD_HINT, passwordProblem } from "@/lib/password"

const african = COUNTRIES.filter((country) => AFRICAN_COUNTRY_CODES.has(country.code))
const others = COUNTRIES.filter((country) => !AFRICAN_COUNTRY_CODES.has(country.code))

const fieldLabels: Record<string, string> = {
  firstName: "Prénom",
  lastName: "Nom",
  email: "E-mail",
  password: "Mot de passe",
  passwordConfirm: "Confirmation",
  country: "Pays",
  acceptsTerms: "Conditions",
}

export default function Inscription() {
  usePageMeta("Créer un compte — Griote Project")
  const { register } = useAuth()
  const [form, setForm] = useState({ firstName: "", lastName: "", email: "", password: "", confirm: "", country: "" })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [notice, setNotice] = useState("")
  const [accepted, setAccepted] = useState(false)
  const [busy, setBusy] = useState(false)
  const [done, setDone] = useState(false)

  const set = (field: keyof typeof form) => (event: { target: { value: string } }) => setForm((previous) => ({ ...previous, [field]: event.target.value }))

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    const next: Record<string, string> = {}
    const weak = passwordProblem(form.password)
    if (weak) next.password = weak
    if (form.password !== form.confirm) next.confirm = "Les mots de passe ne correspondent pas."
    if (!accepted) next.acceptsTerms = "Acceptez les conditions pour créer votre compte."
    setErrors(next)
    setNotice("")
    if (Object.keys(next).length) return

    setBusy(true)
    try {
      await register({
        firstName: form.firstName,
        lastName: form.lastName,
        email: form.email,
        password: form.password,
        passwordConfirm: form.confirm,
        country: form.country || undefined,
        acceptsTerms: accepted,
      })
      setDone(true)
    } catch (err) {
      const details = apiDetails(err)
      if (details) {
        setErrors(Object.fromEntries(details.map((d) => [d.field === "passwordConfirm" ? "confirm" : d.field, `${fieldLabels[d.field] ?? d.field} : ${d.message}`])))
      } else {
        setNotice(apiMessage(err, "L'inscription a échoué. Réessayez dans un instant."))
      }
    } finally {
      setBusy(false)
    }
  }

  if (done) {
    return (
      <Reveal y={16} className="mx-auto flex w-full max-w-md flex-col items-start gap-5">
        <span className="grid size-14 place-items-center rounded-full bg-gold-soft text-gold-deep">
          <Mail className="size-7" />
        </span>
        <h1 className="text-4xl">Vérifiez votre boîte mail</h1>
        <p className="text-muted-foreground">
          Nous avons envoyé un lien à <strong className="text-foreground">{form.email}</strong>. Cliquez dessus pour activer votre compte.
        </p>
        <Button asChild variant="outline">
          <Link to="/connexion">Aller à la connexion</Link>
        </Button>
      </Reveal>
    )
  }

  return (
    <Reveal y={16} className="flex flex-col gap-6">
      <div className="flex flex-col gap-1.5">
        <h1 className="text-[2.4rem]">Créer un compte</h1>
        <p className="text-muted-foreground">Gratuit. Il donne accès aux textes intégraux et au dépôt de votre mémoire.</p>
      </div>

      <form onSubmit={submit} className="flex flex-col gap-4" noValidate>
        {notice && <FormNotice>{notice}</FormNotice>}
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Prénom" error={errors.firstName}>
            {(id) => <IconInput id={id} icon={<User />} autoComplete="given-name" required value={form.firstName} onChange={set("firstName")} />}
          </Field>
          <Field label="Nom" error={errors.lastName}>
            {(id) => <IconInput id={id} icon={<User />} autoComplete="family-name" required value={form.lastName} onChange={set("lastName")} />}
          </Field>
        </div>
        <Field label="Adresse e-mail" error={errors.email}>
          {(id) => <IconInput id={id} icon={<Mail />} type="email" inputMode="email" autoComplete="email" required value={form.email} onChange={set("email")} />}
        </Field>
        <Field label="Pays" error={errors.country}>
          {(id) => (
            <div className="relative">
              <span className="pointer-events-none absolute inset-y-0 left-0 grid w-11 place-items-center text-muted-foreground"><Globe className="size-[1.15rem]" /></span>
            <select
              id={id}
              value={form.country}
              onChange={set("country")}
              className={cn(authControl, "w-full appearance-none border border-input bg-card pr-3 outline-none transition-[border-color,box-shadow] hover:border-foreground/30 focus-visible:border-primary focus-visible:ring-[3px] focus-visible:ring-ring/20")}
            >
              <option value="">Choisir…</option>
              <optgroup label="Afrique">
                {african.map((country) => (
                  <option key={country.code} value={country.code}>{country.name}</option>
                ))}
              </optgroup>
              <optgroup label="Autres pays">
                {others.map((country) => (
                  <option key={country.code} value={country.code}>{country.name}</option>
                ))}
              </optgroup>
            </select>
            </div>
          )}
        </Field>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Mot de passe" error={errors.password}>
            {(id) => <PasswordInput id={id} autoComplete="new-password" required value={form.password} onChange={set("password")} />}
          </Field>
          <Field label="Confirmer" error={errors.confirm}>
            {(id) => <PasswordInput id={id} autoComplete="new-password" required value={form.confirm} onChange={set("confirm")} />}
          </Field>
        </div>
        <div>
          <PasswordStrength value={form.password} />
          <p className="mt-1.5 text-xs text-muted-foreground">{PASSWORD_HINT}</p>
        </div>
        <div>
          <label className="flex items-start gap-3 text-sm text-muted-foreground">
            <Checkbox checked={accepted} onCheckedChange={(value) => setAccepted(value === true)} aria-invalid={Boolean(errors.acceptsTerms)} className="mt-0.5 size-[1.15rem] rounded-[5px]" />
            {/* The pages open in a new tab so what is already typed stays here. */}
            <span>
              J'accepte les{" "}
              <Link to="/cgu" target="_blank" className="font-semibold text-primary underline underline-offset-4">conditions d'utilisation</Link>{" "}
              et j'ai lu la page{" "}
              <Link to="/confidentialite" target="_blank" className="font-semibold text-primary underline underline-offset-4">confidentialité</Link>.
            </span>
          </label>
          {errors.acceptsTerms && <p className="mt-1.5 text-sm text-destructive" role="alert">{errors.acceptsTerms}</p>}
        </div>
        <Button type="submit" size="lg" disabled={busy} className="h-12 rounded-full">
          {busy ? "Création…" : <>Créer mon compte <ArrowRight /></>}
        </Button>
      </form>

      <p className="text-center text-sm text-muted-foreground">
        Déjà membre ?{" "}
        <Link to="/connexion" className="font-semibold text-primary underline-offset-4 hover:underline">
          Se connecter
        </Link>
      </p>
    </Reveal>
  )
}
