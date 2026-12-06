import { useEffect, useMemo, useRef, useState, type ChangeEvent } from "react"
import { Link, useNavigate, useSearchParams } from "react-router-dom"
import { useQuery } from "@tanstack/react-query"
import { AnimatePresence, m } from "motion/react"
import { toast } from "sonner"

import { Field, FormNotice } from "@/components/auth/fields"
import { Check, Page, Trash, Upload } from "@/components/icons"
import { EASE } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Textarea } from "@/components/ui/textarea"
import { useCategories, useTags } from "@/hooks/useContent"
import { usePageMeta } from "@/hooks/usePageMeta"
import { apiMessage } from "@/lib/errors"
import { formatSize } from "@/lib/format"
import { cn } from "@/lib/utils"
import type { Depot } from "@/services/admin.service"
import {
  addDepotProof,
  createDepot,
  deleteDepotDocument,
  getDepotById,
  getDepotProofs,
  getDepotReadiness,
  removeDepotProof,
  submitDepotForReview,
  updateDepot,
  uploadDepotDocument,
  type AcademicFields,
} from "@/services/depot.service"
import type { ProofKind } from "@/types/proof"

const steps = ["Le mémoire", "Le parcours", "Le texte", "Justificatifs", "Envoi"]

const proofKinds: { kind: ProofKind; title: string; help: string }[] = [
  { kind: "IDENTITY", title: "Pièce d'identité", help: "Carte d'identité, passeport ou carte consulaire." },
  { kind: "ENROLMENT", title: "Preuve d'inscription", help: "Carte d'étudiant ou certificat d'inscription." },
  { kind: "WORK", title: "Preuve du travail", help: "Procès-verbal de soutenance, attestation ou page de garde signée." },
]

interface FormState {
  title: string
  description: string
  category_id: string
  tags: string[]
  level: "" | "MASTER" | "DOCTORATE"
  institution_type: "" | "PUBLIC" | "PRIVATE"
  institution: string
  discipline: string
  defense_year: string
  language: string
  supervisor: string
}

const empty: FormState = {
  title: "",
  description: "",
  category_id: "",
  tags: [],
  level: "",
  institution_type: "",
  institution: "",
  discipline: "",
  defense_year: "",
  language: "Français",
  supervisor: "",
}

function fromDepot(depot: Depot): FormState {
  return {
    title: depot.title,
    description: depot.description ?? "",
    category_id: depot.category_id ? String(depot.category_id) : "",
    tags: depot.tags?.map((tag) => String(tag.tag_id)) ?? [],
    level: depot.level ?? "",
    institution_type: depot.institution_type ?? "",
    institution: depot.institution ?? "",
    discipline: depot.discipline ?? "",
    defense_year: depot.defense_year ? String(depot.defense_year) : "",
    language: depot.language ?? "Français",
    supervisor: depot.supervisor ?? "",
  }
}

interface ChoiceProps {
  options: { value: string; label: string }[]
  value: string
  onChange: (value: string) => void
  label: string
}

function Choice({ options, value, onChange, label }: ChoiceProps) {
  return (
    <div role="radiogroup" aria-label={label} className="grid grid-cols-2 gap-2">
      {options.map((option) => (
        <button
          key={option.value}
          type="button"
          role="radio"
          aria-checked={value === option.value}
          onClick={() => onChange(option.value)}
          className={cn(
            "h-12 rounded-lg border text-[0.95rem] font-medium transition-[background-color,border-color,color,transform] duration-200 active:scale-[0.97]",
            value === option.value ? "border-primary bg-primary text-primary-foreground" : "border-input bg-card hover:border-foreground/40",
          )}
        >
          {option.label}
        </button>
      ))}
    </div>
  )
}

function Stepper({ current }: { current: number }) {
  return (
    <nav aria-label="Étapes du dépôt" className="mb-8">
      <div className="relative h-1 overflow-hidden rounded-full bg-secondary">
        <m.div
          className="absolute inset-y-0 left-0 rounded-full bg-accent"
          initial={false}
          animate={{ width: `${((current + 1) / steps.length) * 100}%` }}
          transition={{ duration: 0.6, ease: EASE }}
        />
      </div>
      <p className="mt-3 flex items-baseline justify-between text-sm">
        <span className="font-semibold">{steps[current]}</span>
        <span className="text-muted-foreground">
          Étape {current + 1} sur {steps.length}
        </span>
      </p>
    </nav>
  )
}

export default function DepotCreation() {
  usePageMeta("Déposer un mémoire — Griote Project")
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const [depotId, setDepotId] = useState<string | null>(params.get("id"))
  const [form, setForm] = useState<FormState>(empty)
  const [step, setStep] = useState(0)
  const [direction, setDirection] = useState(1)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState("")
  const fileInput = useRef<HTMLInputElement>(null)
  const proofInput = useRef<HTMLInputElement>(null)
  const pendingProof = useRef<ProofKind | null>(null)
  const { data: categories = [] } = useCategories()
  const { data: tags = [] } = useTags()

  const existing = useQuery({ queryKey: ["depot", depotId], queryFn: () => getDepotById(depotId!), enabled: !!depotId })
  const proofs = useQuery({ queryKey: ["proofs", depotId], queryFn: () => getDepotProofs(depotId!), enabled: !!depotId && step >= 3 })
  const readiness = useQuery({ queryKey: ["readiness", depotId, step], queryFn: () => getDepotReadiness(depotId!), enabled: !!depotId && step === 4 })

  const loaded = useRef(false)
  useEffect(() => {
    if (existing.data && !loaded.current) {
      loaded.current = true
      setForm(fromDepot(existing.data))
    }
  }, [existing.data])

  const set = <K extends keyof FormState>(key: K, value: FormState[K]) => setForm((previous) => ({ ...previous, [key]: value }))
  const input = (key: keyof FormState) => (event: ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => set(key, event.target.value as never)

  const academic = useMemo<AcademicFields>(
    () => ({
      level: form.level || undefined,
      institution_type: form.institution_type || undefined,
      institution: form.institution.trim() || undefined,
      discipline: form.discipline.trim() || undefined,
      defense_year: form.defense_year ? Number(form.defense_year) : undefined,
      language: form.language.trim() || undefined,
      supervisor: form.supervisor.trim() || undefined,
    }),
    [form],
  )

  const move = (to: number) => {
    setDirection(to > step ? 1 : -1)
    setStep(to)
    setError("")
    window.scrollTo({ top: 0, behavior: "smooth" })
  }

  const save = async (): Promise<boolean> => {
    if (!form.title.trim()) return fail("Donnez un titre à votre mémoire.")
    if (!form.category_id) return fail("Choisissez un domaine.")
    setBusy(true)
    try {
      const payload = { title: form.title.trim(), description: form.description.trim(), category_id: form.category_id, tags: form.tags, ...academic }
      if (depotId) await updateDepot(depotId, payload)
      else setDepotId((await createDepot({ ...payload, status: "DRAFT" })).depot_id)
      return true
    } catch (err) {
      return fail(apiMessage(err, "L'enregistrement a échoué. Réessayez."))
    } finally {
      setBusy(false)
    }
  }

  function fail(message: string): false {
    setError(message)
    return false
  }

  const next = async () => {
    if (step === 0) {
      if (!form.title.trim()) return void fail("Donnez un titre à votre mémoire.")
      if (!form.category_id) return void fail("Choisissez un domaine.")
    }
    if (step === 1 && !(await save())) return
    move(step + 1)
  }

  const refreshDocuments = () => existing.refetch()

  const addDocuments = async (event: ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(event.target.files ?? [])
    event.target.value = ""
    if (!depotId || files.length === 0) return
    setBusy(true)
    try {
      for (const file of files) await uploadDepotDocument(depotId, file)
      await refreshDocuments()
    } catch {
      setError("Un fichier n'a pas pu être envoyé. Vérifiez sa taille et son format.")
    } finally {
      setBusy(false)
    }
  }

  const addProof = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    event.target.value = ""
    const kind = pendingProof.current
    if (!depotId || !file || !kind) return
    setBusy(true)
    try {
      await addDepotProof(depotId, kind, file)
      await proofs.refetch()
    } catch {
      setError("Le justificatif n'a pas pu être envoyé.")
    } finally {
      setBusy(false)
    }
  }

  const submit = async () => {
    if (!depotId) return
    setBusy(true)
    try {
      await submitDepotForReview(depotId)
      toast.success("Votre mémoire est envoyé à la relecture.")
      navigate("/mon-compte?onglet=memoires")
    } catch (err) {
      setError(apiMessage(err, "L'envoi a échoué. Réessayez."))
    } finally {
      setBusy(false)
    }
  }

  const documents = existing.data?.documents ?? []
  const toggleTag = (id: string) => set("tags", form.tags.includes(id) ? form.tags.filter((t) => t !== id) : [...form.tags, id])

  return (
    <div className="mx-auto max-w-2xl px-5 py-6 sm:px-8 sm:py-8">
      <Link to="/mon-compte?onglet=memoires" className="text-sm text-muted-foreground transition-colors hover:text-foreground">
        ← Mes mémoires
      </Link>
      <h1 className="mt-2 mb-5 text-[1.7rem] sm:text-3xl">{params.get("id") ? "Modifier mon mémoire" : "Déposer un mémoire"}</h1>
      <Stepper current={step} />

      <div className="relative overflow-hidden">
        <AnimatePresence mode="wait" custom={direction} initial={false}>
          <m.div
            key={step}
            custom={direction}
            initial={{ opacity: 0, x: direction * 40 }}
            animate={{ opacity: 1, x: 0 }}
            exit={{ opacity: 0, x: direction * -40 }}
            transition={{ duration: 0.35, ease: EASE }}
            className="flex flex-col gap-6 pb-2"
          >
            {error && <FormNotice>{error}</FormNotice>}

            {step === 0 && (
              <>
                <Field label="Titre">
                  {(id) => <Input id={id} value={form.title} onChange={input("title")} maxLength={255} />}
                </Field>
                <Field label="Résumé" hint="Ce texte est public : il aide les lecteurs à trouver votre travail.">
                  {(id) => <Textarea id={id} rows={6} value={form.description} onChange={input("description")} />}
                </Field>
                <Field label="Domaine">
                  {(id) => (
                    <select
                      id={id}
                      value={form.category_id}
                      onChange={(event) => set("category_id", event.target.value)}
                      className="h-11 w-full rounded-lg border border-input bg-card px-3 text-base outline-none focus-visible:border-primary focus-visible:ring-[3px] focus-visible:ring-ring/20"
                    >
                      <option value="">Choisir…</option>
                      {categories.map((category) => (
                        <option key={category.category_id} value={category.category_id}>{category.name}</option>
                      ))}
                    </select>
                  )}
                </Field>
                {tags.length > 0 && (
                  <fieldset>
                    <legend className="mb-2 text-sm font-medium">Mots-clés</legend>
                    <div className="flex flex-wrap gap-2">
                      {tags.map((tag) => {
                        const active = form.tags.includes(String(tag.tag_id))
                        return (
                          <button
                            key={tag.tag_id}
                            type="button"
                            aria-pressed={active}
                            onClick={() => toggleTag(String(tag.tag_id))}
                            className={cn("rounded-full border px-3.5 py-1.5 text-sm transition-[background-color,color,border-color,transform] duration-200 active:scale-95", active ? "border-ink bg-ink text-white" : "border-input bg-card hover:border-foreground/40")}
                          >
                            {tag.name}
                          </button>
                        )
                      })}
                    </div>
                  </fieldset>
                )}
              </>
            )}

            {step === 1 && (
              <>
                <Field label="Niveau">
                  {() => <Choice label="Niveau" value={form.level} onChange={(v) => set("level", v as FormState["level"])} options={[{ value: "MASTER", label: "Master" }, { value: "DOCTORATE", label: "Doctorat" }]} />}
                </Field>
                <Field label="Type d'établissement">
                  {() => <Choice label="Type d'établissement" value={form.institution_type} onChange={(v) => set("institution_type", v as FormState["institution_type"])} options={[{ value: "PUBLIC", label: "Public" }, { value: "PRIVATE", label: "Privé" }]} />}
                </Field>
                <Field label="Établissement">
                  {(id) => <Input id={id} value={form.institution} onChange={input("institution")} />}
                </Field>
                <Field label="Discipline">
                  {(id) => <Input id={id} value={form.discipline} onChange={input("discipline")} />}
                </Field>
                <div className="grid gap-6 sm:grid-cols-2">
                  <Field label="Année de soutenance" hint="Seuls les travaux soutenus sont acceptés.">
                    {(id) => <Input id={id} inputMode="numeric" maxLength={4} value={form.defense_year} onChange={input("defense_year")} />}
                  </Field>
                  <Field label="Langue">
                    {(id) => <Input id={id} value={form.language} onChange={input("language")} />}
                  </Field>
                </div>
                <Field label="Direction de recherche">
                  {(id) => <Input id={id} value={form.supervisor} onChange={input("supervisor")} />}
                </Field>
              </>
            )}

            {step === 2 && (
              <>
                <p className="text-muted-foreground">Ajoutez le texte intégral au format PDF. Il sera réservé aux membres connectés.</p>
                <input ref={fileInput} type="file" accept="application/pdf,.pdf,.doc,.docx" multiple hidden onChange={addDocuments} />
                <button
                  type="button"
                  onClick={() => fileInput.current?.click()}
                  disabled={busy}
                  className="flex flex-col items-center gap-2 rounded-2xl border-2 border-dashed border-input bg-card px-6 py-10 text-center transition-colors hover:border-primary hover:bg-blue-soft/40 disabled:opacity-60"
                >
                  <Upload className="size-7 text-primary" />
                  <span className="font-semibold">Choisir un fichier</span>
                  <span className="text-sm text-muted-foreground">PDF recommandé</span>
                </button>
                <ul className="flex flex-col gap-2">
                  {documents.map((doc) => (
                    <li key={doc.document_id} className="flex items-center gap-3 rounded-xl border border-border bg-card p-3">
                      <Page className="size-5 text-primary" />
                      <span className="min-w-0 flex-1 truncate">{doc.filename}</span>
                      <span className="text-sm text-muted-foreground">{formatSize(doc.file_size)}</span>
                      <button
                        type="button"
                        aria-label={`Retirer ${doc.filename}`}
                        className="grid size-9 place-items-center rounded-lg text-muted-foreground transition-colors hover:bg-destructive/10 hover:text-destructive"
                        onClick={async () => {
                          await deleteDepotDocument(depotId!, doc.document_id)
                          refreshDocuments()
                        }}
                      >
                        <Trash className="size-[1.1rem]" />
                      </button>
                    </li>
                  ))}
                </ul>
              </>
            )}

            {step === 3 && (
              <>
                <p className="text-muted-foreground">
                  Ces pièces ne sont vues que par vous et l'équipe de relecture. Elles ne sont jamais publiques et sont effacées 30 jours après la décision.
                </p>
                <input ref={proofInput} type="file" accept="application/pdf,image/*" hidden onChange={addProof} />
                <ul className="flex flex-col gap-3">
                  {proofKinds.map(({ kind, title, help }) => {
                    const given = proofs.data?.find((proof) => proof.kind === kind)
                    return (
                      <li key={kind} className="flex items-center gap-4 rounded-xl border border-border bg-card p-4">
                        <span className={cn("grid size-10 shrink-0 place-items-center rounded-full", given ? "bg-success/15 text-success" : "bg-secondary text-muted-foreground")}>
                          {given ? <Check className="size-5" /> : <Upload className="size-5" />}
                        </span>
                        <div className="min-w-0 flex-1">
                          <p className="font-semibold">{title}</p>
                          <p className="text-sm text-muted-foreground">{help}</p>
                        </div>
                        {given ? (
                          <Button
                            variant="ghost"
                            size="sm"
                            onClick={async () => {
                              await removeDepotProof(depotId!, given.proof_id)
                              proofs.refetch()
                            }}
                          >
                            Retirer
                          </Button>
                        ) : (
                          <Button
                            variant="outline"
                            size="sm"
                            disabled={busy}
                            onClick={() => {
                              pendingProof.current = kind
                              proofInput.current?.click()
                            }}
                          >
                            Ajouter
                          </Button>
                        )}
                      </li>
                    )
                  })}
                </ul>
                <p className="rounded-lg bg-gold-soft p-4 text-sm text-ink">En ajoutant un justificatif, vous consentez à ce que l'équipe l'examine pour vérifier votre travail.</p>
              </>
            )}

            {step === 4 && (
              <>
                <h2 className="text-2xl">{readiness.data?.ready ? "Tout est prêt" : "Il manque encore quelque chose"}</h2>
                {readiness.data && !readiness.data.ready && (
                  <ul className="flex flex-col gap-2">
                    {readiness.data.missing.map((item) => (
                      <li key={item} className="flex items-start gap-3 rounded-lg border border-warning/30 bg-warning/5 p-3 text-sm">
                        <span aria-hidden className="mt-1.5 size-2 shrink-0 rotate-45 bg-warning" />
                        {item}
                      </li>
                    ))}
                  </ul>
                )}
                {readiness.data?.ready && <p className="text-muted-foreground">Un relecteur va contrôler votre identité, votre inscription et l'authenticité du travail. Vous serez prévenu par e-mail.</p>}
              </>
            )}
          </m.div>
        </AnimatePresence>
      </div>

      <div className="sticky bottom-20 z-10 mt-8 flex gap-3 rounded-2xl border border-border bg-background p-3 lg:bottom-4">
        {step > 0 && (
          <Button variant="outline" size="lg" onClick={() => move(step - 1)} disabled={busy}>
            Retour
          </Button>
        )}
        {step < steps.length - 1 ? (
          <Button size="lg" className="flex-1" onClick={next} disabled={busy}>
            {busy ? "…" : "Continuer"}
          </Button>
        ) : (
          <Button size="lg" variant="accent" className="flex-1" onClick={submit} disabled={busy || !readiness.data?.ready}>
            Envoyer à la relecture
          </Button>
        )}
      </div>
    </div>
  )
}
