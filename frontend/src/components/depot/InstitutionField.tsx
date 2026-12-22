import { useState } from "react"
import { toast } from "sonner"

import { SearchSelect, type SearchOption } from "@/components/depot/SearchSelect"
import { Button } from "@/components/ui/button"
import { apiMessage } from "@/lib/errors"
import { cn } from "@/lib/utils"
import { proposeInstitution } from "@/services/institution.service"
import type { Institution, InstitutionType } from "@/types/institution"

interface InstitutionFieldProps {
  id: string
  institutions: Institution[]
  /** The name the thesis is filed under. */
  value: string
  /** What a thesis already filed here says about its school when the list does not know it. */
  legacy?: { name: string; type?: InstitutionType }
  invalid?: boolean
  onChange: (institution: { name: string; type: InstitutionType }) => void
  onAdded: () => void
}

/** The schools of the list; a missing one is added on the spot, once its kind (public or private) is given. */
export function InstitutionField({ id, institutions, value, legacy, invalid, onChange, onAdded }: InstitutionFieldProps) {
  const [pending, setPending] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  const options: SearchOption[] = institutions.map((institution) => ({
    value: institution.name,
    label: institution.name,
    hint: [institution.acronym, institution.type === "PUBLIC" ? "Public" : "Privé"].filter(Boolean).join(" · "),
  }))
  if (legacy?.name && !institutions.some((institution) => institution.name === legacy.name)) options.unshift({ value: legacy.name, label: legacy.name })

  const add = async (type: InstitutionType) => {
    if (!pending) return
    setBusy(true)
    try {
      const created = await proposeInstitution(pending, type)
      onAdded()
      onChange({ name: created.name, type: created.type })
      setPending(null)
    } catch (err) {
      toast.error(apiMessage(err, "L'établissement n'a pas pu être ajouté."))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="flex flex-col gap-3">
      <SearchSelect
        id={id}
        value={value}
        options={options}
        invalid={invalid}
        placeholder="Choisir votre établissement"
        searchPlaceholder="Chercher : Yaoundé, UCAC, polytechnique…"
        addLabel="Ajouter l'établissement"
        onCreate={setPending}
        onChange={(name) => {
          const found = institutions.find((institution) => institution.name === name)
          onChange({ name, type: found?.type ?? legacy?.type ?? "PUBLIC" })
        }}
      />
      {pending && (
        <div className={cn("flex flex-col gap-3 rounded-xl border border-border bg-secondary/60 p-4")}>
          <p className="text-sm">
            <strong>{pending}</strong> est un établissement…
          </p>
          <div className="grid grid-cols-2 gap-2">
            <Button type="button" variant="outline" disabled={busy} onClick={() => void add("PUBLIC")}>Public</Button>
            <Button type="button" variant="outline" disabled={busy} onClick={() => void add("PRIVATE")}>Privé</Button>
          </div>
          <button type="button" onClick={() => setPending(null)} className="self-start text-sm text-muted-foreground underline underline-offset-4">Annuler</button>
        </div>
      )}
    </div>
  )
}
