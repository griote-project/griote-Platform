import { useState, type FormEvent } from "react"
import { Link, useLocation } from "react-router-dom"
import { useMutation } from "@tanstack/react-query"
import { toast } from "sonner"

import { useAuth } from "@/auth/useAuth"
import { Button } from "@/components/ui/button"
import { Label } from "@/components/ui/label"
import { Textarea } from "@/components/ui/textarea"
import { apiMessage } from "@/lib/errors"
import { writeToAuthor } from "@/services/author.service"
import type { AuthorProfile } from "@/types/author"

const MAX = 2000

/** How to reach an author: their address when they show it, and a message through the platform when they accept them. */
export function ContactAuthor({ author }: { author: AuthorProfile }) {
  const { user, isAuthenticated } = useAuth()
  const location = useLocation()
  const [message, setMessage] = useState("")
  const [sent, setSent] = useState(false)

  const send = useMutation({
    mutationFn: () => writeToAuthor(String(author.user_id), message),
    onSuccess: () => {
      setSent(true)
      setMessage("")
    },
    onError: (error) => toast.error(apiMessage(error, "Le message n'est pas parti. Réessayez dans un instant.")),
  })

  if (String(user?.user_id) === String(author.user_id)) {
    return (
      <Button asChild variant="outline" className="rounded-full">
        <Link to="/mon-compte?onglet=profil">Modifier mon profil</Link>
      </Button>
    )
  }

  const submit = (event: FormEvent) => {
    event.preventDefault()
    send.mutate()
  }

  return (
    <div className="flex flex-col gap-4">
      {author.email && (
        <a href={`mailto:${author.email}`} className="font-medium break-all underline underline-offset-4 hover:text-accent">{author.email}</a>
      )}
      {!author.contactable && !author.email && <p className="text-muted-foreground">{author.first_name} ne reçoit pas de messages pour le moment.</p>}
      {author.contactable && !isAuthenticated && (
        <Button asChild className="self-start rounded-full">
          <Link to="/connexion" state={{ from: location }}>Se connecter pour écrire</Link>
        </Button>
      )}
      {author.contactable && isAuthenticated && sent && (
        <p role="status" className="rounded-xl bg-success/15 p-4 font-medium">Message envoyé. {author.first_name} pourra vous répondre par e-mail.</p>
      )}
      {author.contactable && isAuthenticated && !sent && (
        <form onSubmit={submit} className="flex flex-col gap-3">
          <Label htmlFor="message">Votre message</Label>
          <Textarea id="message" rows={5} maxLength={MAX} required value={message} onChange={(event) => setMessage(event.target.value)} />
          <p className="text-sm text-muted-foreground">{author.first_name} recevra votre nom et votre adresse e-mail pour vous répondre.</p>
          <Button type="submit" className="self-start rounded-full" disabled={!message.trim() || send.isPending}>
            {send.isPending ? "Envoi…" : "Envoyer"}
          </Button>
        </form>
      )}
    </div>
  )
}
