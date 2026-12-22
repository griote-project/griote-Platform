import { useState, type FormEvent } from "react"

import { Button } from "@/components/ui/button"
import { DialogFooter } from "@/components/ui/dialog"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import type { InstitutionData } from "@/services/institution.service"
import type { InstitutionType } from "@/types/institution"
import { cn } from "@/lib/utils"

interface InstitutionFormProps {
  initialValues?: { name: string; acronym?: string | null; type: InstitutionType }
  loading?: boolean
  onSubmit: (data: Required<Pick<InstitutionData, "name" | "type">> & { acronym: string }) => void
}

export default function InstitutionForm({ initialValues, loading, onSubmit }: InstitutionFormProps) {
  const [name, setName] = useState(initialValues?.name ?? "")
  const [acronym, setAcronym] = useState(initialValues?.acronym ?? "")
  const [type, setType] = useState<InstitutionType>(initialValues?.type ?? "PUBLIC")

  const submit = (event: FormEvent) => {
    event.preventDefault()
    onSubmit({ name: name.trim(), acronym: acronym.trim(), type })
  }

  return (
    <form onSubmit={submit} className="space-y-4">
      <div className="space-y-1.5">
        <Label htmlFor="institution-name">Nom</Label>
        <Input id="institution-name" value={name} onChange={(event) => setName(event.target.value)} maxLength={255} required />
      </div>
      <div className="space-y-1.5">
        <Label htmlFor="institution-acronym">Sigle</Label>
        <Input id="institution-acronym" value={acronym} onChange={(event) => setAcronym(event.target.value)} maxLength={30} placeholder="UY1, UCAC…" />
      </div>
      <fieldset className="space-y-1.5">
        <legend className="text-sm font-medium">Statut</legend>
        <div role="radiogroup" aria-label="Statut" className="grid grid-cols-2 gap-2">
          {([["PUBLIC", "Public"], ["PRIVATE", "Privé"]] as const).map(([value, label]) => (
            <button
              key={value}
              type="button"
              role="radio"
              aria-checked={type === value}
              onClick={() => setType(value)}
              className={cn("h-11 rounded-lg border text-sm font-medium transition-colors", type === value ? "border-primary bg-primary text-primary-foreground" : "border-input bg-card hover:border-foreground/40")}
            >
              {label}
            </button>
          ))}
        </div>
      </fieldset>
      <DialogFooter>
        <Button type="submit" disabled={loading || !name.trim()}>
          {loading ? "En cours…" : initialValues ? "Mettre à jour" : "Créer"}
        </Button>
      </DialogFooter>
    </form>
  )
}
