import { useEffect, useState, type FormEvent } from "react"
import { Link, useNavigate, useSearchParams } from "react-router-dom"
import { toast } from "sonner"

import { Field, IconInput } from "@/components/auth/fields"
import { Check, Mail, Xmark } from "@/components/icons"
import { Button } from "@/components/ui/button"
import { Reveal } from "@/components/motion/primitives"
import { usePageMeta } from "@/hooks/usePageMeta"
import { apiMessage } from "@/lib/errors"
import { resendVerificationEmail, verifyEmail } from "@/services/auth.service"

type State = "loading" | "success" | "error"

export default function VerifyEmail() {
  usePageMeta("Vérification de l'e-mail — Griote Project")
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const token = params.get("token")
  const [state, setState] = useState<State>(token ? "loading" : "error")
  const [message, setMessage] = useState(token ? "" : "Le lien est incomplet. Ouvrez-le de nouveau depuis votre e-mail.")
  const [email, setEmail] = useState("")

  useEffect(() => {
    if (!token) return
    verifyEmail(token)
      .then((data) => {
        setState("success")
        setMessage(data.message || "Votre adresse est vérifiée.")
        window.setTimeout(() => navigate("/connexion"), 3000)
      })
      .catch((err) => {
        setState("error")
        setMessage(apiMessage(err, "Ce lien n'est plus valide."))
      })
  }, [token, navigate])

  const resend = async (event: FormEvent) => {
    event.preventDefault()
    try {
      await resendVerificationEmail(email)
      toast.success("Nouvel e-mail envoyé.")
      setEmail("")
    } catch {
      toast.error("L'envoi a échoué. Réessayez dans un instant.")
    }
  }

  return (
    <Reveal y={16} className="flex flex-col items-start gap-5">
      {state === "loading" && <h1 className="text-4xl">Vérification en cours…</h1>}
      {state === "success" && (
        <>
          <span className="grid size-14 place-items-center rounded-full bg-success/15 text-success">
            <Check className="size-7" />
          </span>
          <h1 className="text-4xl">Adresse vérifiée</h1>
          <p className="text-muted-foreground">{message} Vous allez être redirigé vers la connexion.</p>
          <Button asChild>
            <Link to="/connexion">Se connecter</Link>
          </Button>
        </>
      )}
      {state === "error" && (
        <>
          <span className="grid size-14 place-items-center rounded-full bg-destructive/10 text-destructive">
            <Xmark className="size-7" />
          </span>
          <h1 className="text-4xl">Lien invalide</h1>
          <p className="text-muted-foreground">{message}</p>
          <form onSubmit={resend} className="flex w-full flex-col gap-4">
            <Field label="Recevoir un nouveau lien">
              {(id) => <IconInput id={id} icon={<Mail />} type="email" required inputMode="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="Votre adresse e-mail" />}
            </Field>
            <Button type="submit" variant="outline">Envoyer</Button>
          </form>
        </>
      )}
    </Reveal>
  )
}
