import { useState } from "react"
import { useQuery, useQueryClient } from "@tanstack/react-query"
import { toast } from "sonner"

import { Label } from "@/components/ui/label"
import { Switch } from "@/components/ui/switch"
import { apiMessage } from "@/lib/errors"
import { getProfile, setContactable, setEmailPublic } from "@/services/user.service"

interface PreferenceProps {
  id: string
  label: string
  hint: string
  value: boolean
  save: (value: boolean) => Promise<unknown>
  onSaved: () => void
}

function Preference({ id, label, hint, value, save, onSaved }: PreferenceProps) {
  const [checked, setChecked] = useState(value)
  const [saving, setSaving] = useState(false)

  const change = async (next: boolean) => {
    setChecked(next)
    setSaving(true)
    try {
      await save(next)
      onSaved()
    } catch (error) {
      setChecked(!next)
      toast.error(apiMessage(error, "Votre choix n'a pas été enregistré. Réessayez."))
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="flex items-start justify-between gap-6 py-4">
      <div className="min-w-0">
        <Label htmlFor={id} className="font-medium">{label}</Label>
        <p id={`${id}-hint`} className="mt-1 text-sm text-muted-foreground">{hint}</p>
      </div>
      <Switch id={id} aria-describedby={`${id}-hint`} checked={checked} disabled={saving} onCheckedChange={change} />
    </div>
  )
}

/** What readers may do from the member's public page. Each choice is saved as soon as it is made. */
export function ContactPreferences() {
  const client = useQueryClient()
  // Read from the API: the copy kept by the session does not carry these choices.
  const { data: user } = useQuery({ queryKey: ["my-profile"], queryFn: getProfile })
  const onSaved = () => client.invalidateQueries({ queryKey: ["my-profile"] })
  if (!user) return null
  return (
    <section className="mt-10 border-t border-border pt-8">
      <h2 className="text-xl">Votre page publique</h2>
      <p className="mt-1 text-sm text-muted-foreground">Elle existe dès qu'un de vos travaux est en ligne.</p>
      <div className="mt-2 divide-y divide-border">
        <Preference id="contactable" label="Recevoir des messages" hint="Un membre connecté peut vous écrire. Il ne voit pas votre adresse." value={user.contactable ?? true} save={setContactable} onSaved={onSaved} />
        <Preference id="email-public" label="Montrer mon adresse e-mail à tous" hint={`${user.email} sera visible par toute personne qui ouvre votre page.`} value={user.email_public ?? false} save={setEmailPublic} onSaved={onSaved} />
      </div>
    </section>
  )
}
