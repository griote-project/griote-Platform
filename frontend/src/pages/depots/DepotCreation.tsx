import { useEffect, useMemo, useRef, useState, type ChangeEvent, type DragEvent } from "react"
import { Link, useNavigate, useSearchParams } from "react-router-dom"
import { useQuery } from "@tanstack/react-query"
import { AnimatePresence, m } from "motion/react"
import { toast } from "sonner"

import { Field, FormNotice } from "@/components/auth/fields"
import { InstitutionField } from "@/components/depot/InstitutionField"
import { SearchSelect } from "@/components/depot/SearchSelect"
import { TagPicker } from "@/components/depot/TagPicker"
import { Check, Trash, Upload } from "@/components/icons"
import { EASE } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { Checkbox } from "@/components/ui/checkbox"
import { Input } from "@/components/ui/input"
import { Textarea } from "@/components/ui/textarea"
import { useCategories, useInstitutions, useTags } from "@/hooks/useContent"
import { usePageMeta } from "@/hooks/usePageMeta"
import { apiMessage, uploadMessage } from "@/lib/errors"
import { splitDocuments } from "@/lib/documents"
import { isPdf, MAX_DOCUMENT_MB, MAX_PROOF_MB, tooLarge, withPdfType } from "@/lib/files"
import { formatSize } from "@/lib/format"
import { cn } from "@/lib/utils"
import type { Depot } from "@/services/admin.service"
import { proposeCategory } from "@/services/category.service"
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
import { proposeTag } from "@/services/tag.service"
import type { InstitutionType } from "@/types/institution"
import type { ProofKind } from "@/types/proof"

type Kind = "THESIS" | "PUBLICATION"
type StepId = "work" | "path" | "text" | "proofs" | "send"

/** A thesis also gives its proofs; a publication goes straight from the text to the sending. */
const FLOWS: Record<Kind, StepId[]> = {
  THESIS: ["work", "path", "text", "proofs", "send"],
  PUBLICATION: ["work", "path", "text", "send"],
}

const STEP_LABELS: Record<Kind, Record<StepId, string>> = {
  THESIS: { work: "Le mémoire", path: "Le parcours", text: "Le texte", proofs: "Justificatifs", send: "Envoi" },
  PUBLICATION: { work: "La publication", path: "Les détails", text: "Le texte", proofs: "Justificatifs", send: "Envoi" },
}

const LANGUAGES = ["Français", "Anglais"]
const FIRST_YEAR = 1950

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
  institution: string
  institution_type: "" | InstitutionType
  defense_year: string
  language: string
  supervisor: string
  supervisor_email: string
  research_unit: string
  doi: string
  venue: string
}

type Errors = Partial<Record<keyof FormState | "document" | "rights", string>>

const empty: FormState = {
  title: "",
  description: "",
  category_id: "",
  tags: [],
  institution: "",
  institution_type: "",
  defense_year: "",
  language: "Français",
  supervisor: "",
  supervisor_email: "",
  research_unit: "",
  doi: "",
  venue: "",
}

function fromDepot(depot: Depot): FormState {
  return {
    title: depot.title,
    description: depot.description ?? "",
    category_id: depot.category_id ? String(depot.category_id) : "",
    tags: depot.tags?.map((tag) => String(tag.tag_id)) ?? [],
    institution: depot.institution ?? "",
    institution_type: depot.institution_type ?? "",
    defense_year: depot.defense_year ? String(depot.defense_year) : "",
    language: depot.language ?? "Français",
    supervisor: depot.supervisor ?? "",
    supervisor_email: depot.supervisor_email ?? "",
    research_unit: depot.research_unit ?? "",
    doi: depot.doi ?? "",
    venue: depot.venue ?? "",
  }
}

/** What stops a step from being left, by field: the form says so next to the field, not in a corner. */
function check(id: StepId, kind: Kind, form: FormState, documents: number): Errors {
  const errors: Errors = {}
  if (id === "work") {
    if (!form.title.trim()) errors.title = kind === "PUBLICATION" ? "Donnez un titre à votre publication." : "Donnez un titre à votre mémoire."
    if (!form.description.trim()) errors.description = "Écrivez un court résumé : il est public."
    if (!form.category_id) errors.category_id = "Choisissez un domaine, ou ajoutez le vôtre."
  }
  if (id === "path") {
    if (kind === "PUBLICATION") {
      if (!form.research_unit.trim()) errors.research_unit = "Indiquez votre laboratoire, centre ou institut de recherche."
      if (form.doi.trim() && !/^(https?:\/\/(dx\.)?doi\.org\/|doi:\s*)?10\.\d{4,9}\/\S+$/i.test(form.doi.trim())) errors.doi = "Ce DOI n'est pas valide. Exemple : 10.1000/xyz123"
    } else {
      if (!form.institution) errors.institution = "Choisissez votre établissement, ou ajoutez-le."
      if (form.supervisor_email.trim() && !/^[^\s@<>]+@[^\s@<>]+\.[^\s@<>]+$/.test(form.supervisor_email.trim())) errors.supervisor_email = "Cette adresse e-mail n'est pas valide."
    }
    const year = Number(form.defense_year)
    if (!/^\d{4}$/.test(form.defense_year)) errors.defense_year = "Indiquez l'année sur quatre chiffres."
    else if (year < FIRST_YEAR || year > new Date().getFullYear()) errors.defense_year = kind === "PUBLICATION" ? `Entre ${FIRST_YEAR} et ${new Date().getFullYear()}.` : `Entre ${FIRST_YEAR} et ${new Date().getFullYear()} : seuls les travaux soutenus sont acceptés.`
    if (!form.language) errors.language = "Choisissez la langue du travail."
  }
  if (id === "text" && documents === 0) errors.document = "Le texte intégral au format PDF est obligatoire."
  return errors
}

function Stepper({ current, labels }: { current: number; labels: string[] }) {
  return (
    <nav aria-label="Étapes du dépôt" className="mb-8">
      <div className="relative h-1 overflow-hidden rounded-full bg-secondary">
        <m.div
          className="absolute inset-y-0 left-0 rounded-full bg-accent"
          initial={false}
          animate={{ width: `${((current + 1) / labels.length) * 100}%` }}
          transition={{ duration: 0.6, ease: EASE }}
        />
      </div>
      <p className="mt-3 flex items-baseline justify-between text-sm">
        <span className="font-semibold">{labels[current]}</span>
        <span className="text-muted-foreground">
          Étape {current + 1} sur {labels.length}
        </span>
      </p>
    </nav>
  )
}

const selectClass =
  "h-11 w-full rounded-lg border bg-card px-3 text-base outline-none focus-visible:border-primary focus-visible:ring-[3px] focus-visible:ring-ring/20"

export default function DepotCreation() {
  const navigate = useNavigate()
  const [params, setParams] = useSearchParams()
  const [depotId, setDepotId] = useState<string | null>(params.get("id"))
  const typeParam = params.get("type")
  const [chosen, setChosen] = useState<Kind | null>(typeParam === "publication" ? "PUBLICATION" : typeParam === "memoire" ? "THESIS" : null)
  const [form, setForm] = useState<FormState>(empty)
  // "Mes mémoires" opens a finished draft straight on its last step.
  const [wantedStep, setStep] = useState(params.get("etape") === "envoi" ? FLOWS.THESIS.length - 1 : 0)
  const [rightsConfirmed, setRightsConfirmed] = useState(false)
  const [direction, setDirection] = useState(1)
  const [busy, setBusy] = useState(false)
  const [dragging, setDragging] = useState(false)
  const [error, setError] = useState("")
  const [errors, setErrors] = useState<Errors>({})
  const fileInput = useRef<HTMLInputElement>(null)
  const proofInput = useRef<HTMLInputElement>(null)
  const rightsBox = useRef<HTMLDivElement>(null)
  const pendingProof = useRef<ProofKind | null>(null)
  const categoriesQuery = useCategories()
  const tagsQuery = useTags()
  const institutionsQuery = useInstitutions()
  const categories = categoriesQuery.data ?? []
  const tags = tagsQuery.data ?? []
  const institutions = institutionsQuery.data ?? []

  const existing = useQuery({ queryKey: ["depot", depotId], queryFn: () => getDepotById(depotId!), enabled: !!depotId })
  // The kind of a draft that already exists is the one it was created with.
  const kind: Kind = existing.data?.kind ?? chosen ?? "THESIS"
  const publication = kind === "PUBLICATION"
  const flow = FLOWS[kind]
  const labels = flow.map((id) => STEP_LABELS[kind][id])
  const step = Math.min(wantedStep, flow.length - 1)
  const stepId = flow[step]
  const lastStep = flow.length - 1
  usePageMeta(publication ? "Déposer une publication — Griote Project" : "Déposer un mémoire — Griote Project")
  const proofs = useQuery({ queryKey: ["proofs", depotId], queryFn: () => getDepotProofs(depotId!), enabled: !!depotId && !publication && (stepId === "proofs" || stepId === "send") })
  const readiness = useQuery({ queryKey: ["readiness", depotId, step], queryFn: () => getDepotReadiness(depotId!), enabled: !!depotId && stepId === "send" })

  const loaded = useRef(false)
  useEffect(() => {
    if (existing.data && !loaded.current) {
      loaded.current = true
      setForm(fromDepot(existing.data))
    }
  }, [existing.data])

  const documents = existing.data?.documents ?? []
  const mainDocument = splitDocuments(documents).main
  const set = <K extends keyof FormState>(key: K, value: FormState[K]) => {
    setForm((previous) => ({ ...previous, [key]: value }))
    setErrors((previous) => ({ ...previous, [key]: undefined }))
  }
  const text = (key: keyof FormState) => (event: ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => set(key, event.target.value as never)

  const academic = useMemo<AcademicFields>(
    () => ({
      ...(publication
        ? { research_unit: form.research_unit.trim() || undefined, doi: form.doi.trim() || undefined, venue: form.venue.trim() || undefined }
        : {
            level: "MASTER" as const,
            institution_type: form.institution_type || undefined,
            institution: form.institution.trim() || undefined,
            supervisor: form.supervisor.trim() || undefined,
          }),
      defense_year: form.defense_year ? Number(form.defense_year) : undefined,
      language: form.language.trim() || undefined,
    }),
    [form, publication],
  )

  const move = (to: number) => {
    setDirection(to > step ? 1 : -1)
    setStep(to)
    setError("")
    setErrors({})
    window.scrollTo({ top: 0, behavior: "smooth" })
  }

  const save = async (): Promise<boolean> => {
    setBusy(true)
    try {
      const payload = { title: form.title.trim(), description: form.description.trim(), category_id: form.category_id, tags: form.tags, ...academic, ...(publication ? {} : { supervisor_email: form.supervisor_email.trim() }) }
      if (depotId) await updateDepot(depotId, payload)
      else setDepotId((await createDepot({ ...payload, status: "DRAFT", kind })).depot_id)
      return true
    } catch (err) {
      setError(apiMessage(err, "L'enregistrement a échoué. Réessayez."))
      return false
    } finally {
      setBusy(false)
    }
  }

  const next = async () => {
    const found = check(stepId, kind, form, documents.length)
    if (Object.keys(found).length > 0) {
      setErrors(found)
      setError("Complétez les champs marqués d'une étoile rouge.")
      return
    }
    // The draft exists from the first step on: leaving the page loses nothing.
    if ((stepId === "work" || stepId === "path") && !(await save())) return
    move(step + 1)
  }

  const addDocuments = async (files: File[]) => {
    if (!depotId || files.length === 0) return
    const pdfs = files.filter(isPdf).map(withPdfType)
    const big = pdfs.find((file) => tooLarge(file, MAX_DOCUMENT_MB))
    if (big) return setError(`« ${big.name} » est trop volumineux : ${MAX_DOCUMENT_MB} Mo au maximum.`)
    if (pdfs.length < files.length) setError("Seuls les fichiers PDF sont acceptés pour le texte intégral.")
    else setError("")
    if (pdfs.length === 0) return
    setBusy(true)
    try {
      for (const file of pdfs) await uploadDepotDocument(depotId, file)
      await existing.refetch()
      setErrors({})
      toast.success(pdfs.length > 1 ? "Fichiers ajoutés." : "Fichier ajouté.")
    } catch (err) {
      setError(uploadMessage(err, "Un fichier n'a pas pu être envoyé. Vérifiez qu'il s'agit bien d'un PDF.", `${MAX_DOCUMENT_MB} Mo`))
    } finally {
      setBusy(false)
    }
  }

  const onPick = (event: ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(event.target.files ?? [])
    event.target.value = ""
    void addDocuments(files)
  }

  const onDrop = (event: DragEvent<HTMLElement>) => {
    event.preventDefault()
    setDragging(false)
    void addDocuments(Array.from(event.dataTransfer.files))
  }

  const addProof = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    event.target.value = ""
    const kind = pendingProof.current
    if (!depotId || !file || !kind) return
    if (tooLarge(file, MAX_PROOF_MB)) return setError(`« ${file.name} » est trop volumineux : ${MAX_PROOF_MB} Mo au maximum.`)
    setBusy(true)
    try {
      await addDepotProof(depotId, kind, withPdfType(file))
      await proofs.refetch()
    } catch (err) {
      setError(uploadMessage(err, "Le justificatif n'a pas pu être envoyé. Envoyez un PDF, un JPEG ou un PNG.", `${MAX_PROOF_MB} Mo`))
    } finally {
      setBusy(false)
    }
  }

  const submit = async () => {
    if (!depotId) return
    if (!rightsConfirmed) {
      setErrors({ rights: "Cochez cette case pour envoyer votre travail." })
      // On a phone the box may be above the fold while the button never leaves the screen.
      rightsBox.current?.scrollIntoView({ block: "start" })
      return
    }
    setBusy(true)
    try {
      await submitDepotForReview(depotId, rightsConfirmed)
      toast.success(publication ? "Votre publication est envoyée, nous la vérifions." : "Votre mémoire est envoyé, nous le vérifions.")
      navigate("/mon-compte?onglet=memoires")
    } catch (err) {
      setError(apiMessage(err, "L'envoi a échoué. Réessayez."))
    } finally {
      setBusy(false)
    }
  }

  const addCategory = async (name: string) => {
    try {
      const created = await proposeCategory(name)
      await categoriesQuery.refetch()
      set("category_id", String(created.category_id))
      toast.success("Domaine ajouté : l'équipe le relira.")
    } catch (err) {
      toast.error(apiMessage(err, "Le domaine n'a pas pu être ajouté."))
    }
  }

  const addTag = async (name: string) => {
    try {
      const created = await proposeTag(name)
      await tagsQuery.refetch()
      return created
    } catch (err) {
      toast.error(apiMessage(err, "Le mot-clé n'a pas pu être ajouté."))
      throw err
    }
  }

  const categoryName = categories.find((category) => String(category.category_id) === form.category_id)?.name
  const proofCount = proofs.data?.length ?? 0

  if (!depotId && !chosen) {
    const options: { kind: Kind; param: string; title: string; text: string }[] = [
      { kind: "THESIS", param: "memoire", title: "Un mémoire de master", text: "Votre mémoire soutenu, en technologies. Nous vérifions votre travail avant de le publier." },
      { kind: "PUBLICATION", param: "publication", title: "Une publication de recherche", text: "Un article ou un papier de recherche, avec ou sans université, rattaché à une unité de recherche." },
    ]
    return (
      <div className="mx-auto max-w-2xl px-5 py-6 sm:px-8 sm:py-8">
        <Link to="/mon-compte?onglet=memoires" className="text-sm text-muted-foreground transition-colors hover:text-foreground">← Mes dépôts</Link>
        <h1 className="mt-2 mb-2 text-[1.7rem] sm:text-3xl">Que souhaitez-vous déposer ?</h1>
        <p className="mb-6 text-muted-foreground">Dans les deux cas, notre équipe relit le travail avant de le publier.</p>
        <ul className="grid gap-4 sm:grid-cols-2">
          {options.map((option) => (
            <li key={option.kind}>
              <button
                type="button"
                onClick={() => {
                  setChosen(option.kind)
                  setParams({ type: option.param }, { replace: true })
                }}
                className="flex h-full w-full flex-col items-start gap-2 rounded-2xl border border-border bg-card p-5 text-left transition-[border-color,transform] duration-200 hover:border-primary active:scale-[0.98]"
              >
                <span className="text-lg font-semibold">{option.title}</span>
                <span className="text-sm text-muted-foreground">{option.text}</span>
              </button>
            </li>
          ))}
        </ul>
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-2xl px-5 py-6 sm:px-8 sm:py-8">
      <Link to="/mon-compte?onglet=memoires" className="text-sm text-muted-foreground transition-colors hover:text-foreground">
        ← Mes dépôts
      </Link>
      <h1 className="mt-2 mb-5 text-[1.7rem] sm:text-3xl">
        {params.get("id") ? (publication ? "Modifier ma publication" : "Modifier mon mémoire") : publication ? "Déposer une publication" : "Déposer un mémoire"}
      </h1>
      <Stepper current={step} labels={labels} />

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

            {stepId === "work" && (
              <>
                <p className="text-sm text-muted-foreground">
                  Les champs marqués d'une <span className="font-semibold text-destructive">*</span> sont obligatoires.
                </p>
                <Field label="Titre" required error={errors.title}>
                  {(id) => <Input id={id} required value={form.title} onChange={text("title")} maxLength={255} aria-invalid={!!errors.title} className="h-11 text-base" />}
                </Field>
                <Field label="Résumé" required error={errors.description} hint="Ce texte est public : il aide les lecteurs à trouver votre travail.">
                  {(id) => <Textarea id={id} required rows={6} value={form.description} onChange={text("description")} aria-invalid={!!errors.description} className="text-base" />}
                </Field>
                <Field label="Domaine" required error={errors.category_id} hint="Le vôtre n'est pas dans la liste ? Tapez-le dans la recherche, puis « Ajouter ».">
                  {(id) => (
                    <SearchSelect
                      id={id}
                      value={form.category_id}
                      options={categories.map((category) => ({ value: String(category.category_id), label: category.name }))}
                      placeholder="Choisir un domaine"
                      searchPlaceholder="Chercher un domaine"
                      addLabel="Ajouter le domaine"
                      invalid={!!errors.category_id}
                      onChange={(value) => set("category_id", value)}
                      onCreate={(name) => void addCategory(name)}
                    />
                  )}
                </Field>
                <Field label="Mots-clés" hint="Facultatif. Jusqu'à huit mots qui décrivent votre travail.">
                  {() => <TagPicker tags={tags} value={form.tags} onChange={(value) => set("tags", value)} onCreate={addTag} />}
                </Field>
              </>
            )}

            {stepId === "path" && publication && (
              <>
                <Field label="Unité de recherche" required error={errors.research_unit} hint="Votre laboratoire, centre ou institut de recherche. Un rattachement à une université n'est pas obligatoire.">
                  {(id) => <Input id={id} required value={form.research_unit} onChange={text("research_unit")} maxLength={255} placeholder="Laboratoire de cybersécurité…" aria-invalid={!!errors.research_unit} className="h-11 text-base" />}
                </Field>
                <div className="grid gap-6 sm:grid-cols-2">
                  <Field label="Année de publication" required error={errors.defense_year}>
                    {(id) => <Input id={id} required inputMode="numeric" maxLength={4} placeholder="2024" value={form.defense_year} onChange={text("defense_year")} aria-invalid={!!errors.defense_year} className="h-11 text-base" />}
                  </Field>
                  <Field label="Langue" required error={errors.language}>
                    {(id) => (
                      <select id={id} required value={form.language} onChange={(event) => set("language", event.target.value)} className={cn(selectClass, errors.language ? "border-destructive" : "border-input")}>
                        {[...new Set([...LANGUAGES, form.language].filter(Boolean))].map((language) => (
                          <option key={language} value={language}>{language}</option>
                        ))}
                      </select>
                    )}
                  </Field>
                </div>
                <Field label="Revue ou conférence" hint="Facultatif. Là où le travail a paru ou sera présenté.">
                  {(id) => <Input id={id} value={form.venue} onChange={text("venue")} maxLength={255} className="h-11 text-base" />}
                </Field>
                <Field label="DOI" error={errors.doi} hint="Facultatif. Par exemple 10.1000/xyz123, ou son lien doi.org.">
                  {(id) => <Input id={id} value={form.doi} onChange={text("doi")} maxLength={255} placeholder="10.1000/xyz123" aria-invalid={!!errors.doi} className="h-11 text-base" />}
                </Field>
              </>
            )}

            {stepId === "path" && !publication && (
              <>
                <Field label="Établissement" required error={errors.institution} hint="Le vôtre n'est pas dans la liste ? Tapez son nom dans la recherche, puis « Ajouter ».">
                  {(id) => (
                    <InstitutionField
                      id={id}
                      institutions={institutions}
                      value={form.institution}
                      legacy={existing.data?.institution ? { name: existing.data.institution, type: existing.data.institution_type ?? undefined } : undefined}
                      invalid={!!errors.institution}
                      onAdded={() => void institutionsQuery.refetch()}
                      onChange={({ name, type }) => {
                        set("institution", name)
                        set("institution_type", type)
                      }}
                    />
                  )}
                </Field>
                <div className="grid gap-6 sm:grid-cols-2">
                  <Field label="Année de soutenance" required error={errors.defense_year} hint="Seuls les travaux soutenus sont acceptés.">
                    {(id) => <Input id={id} required inputMode="numeric" maxLength={4} placeholder="2024" value={form.defense_year} onChange={text("defense_year")} aria-invalid={!!errors.defense_year} className="h-11 text-base" />}
                  </Field>
                  <Field label="Langue" required error={errors.language}>
                    {(id) => (
                      <select id={id} required value={form.language} onChange={(event) => set("language", event.target.value)} className={cn(selectClass, errors.language ? "border-destructive" : "border-input")}>
                        {[...new Set([...LANGUAGES, form.language].filter(Boolean))].map((language) => (
                          <option key={language} value={language}>{language}</option>
                        ))}
                      </select>
                    )}
                  </Field>
                </div>
                <Field label="Direction de recherche" hint="Facultatif. Le nom de votre directeur ou directrice de mémoire.">
                  {(id) => <Input id={id} value={form.supervisor} onChange={text("supervisor")} className="h-11 text-base" />}
                </Field>
                <Field label="E-mail de l'encadreur" error={errors.supervisor_email} hint="Facultatif, jamais public. Il nous permet de vérifier son accord : prévenez cette personne avant de donner son adresse.">
                  {(id) => <Input id={id} type="email" inputMode="email" autoComplete="off" maxLength={255} value={form.supervisor_email} onChange={text("supervisor_email")} aria-invalid={!!errors.supervisor_email} className="h-11 text-base" />}
                </Field>
              </>
            )}

            {stepId === "text" && (
              <>
                <div>
                  <h2 className="text-xl">
                    Le texte intégral <span aria-hidden className="text-destructive">*</span>
                    <span className="sr-only"> (obligatoire)</span>
                  </h2>
                  <p className="mt-1 text-muted-foreground">Ajoutez {publication ? "votre publication" : "votre mémoire"} au format PDF. Le texte intégral sera réservé aux membres connectés.</p>
                </div>
                <input ref={fileInput} type="file" accept="application/pdf,.pdf" multiple hidden onChange={onPick} />
                <button
                  type="button"
                  onClick={() => fileInput.current?.click()}
                  onDragOver={(event) => {
                    event.preventDefault()
                    setDragging(true)
                  }}
                  onDragLeave={() => setDragging(false)}
                  onDrop={onDrop}
                  disabled={busy}
                  className={cn(
                    "flex flex-col items-center gap-2 rounded-2xl border-2 border-dashed bg-card px-6 py-12 text-center transition-colors hover:border-primary hover:bg-blue-soft/40 disabled:opacity-60",
                    dragging ? "border-primary bg-blue-soft/40" : errors.document ? "border-destructive" : "border-input",
                  )}
                >
                  <Upload className="size-8 text-primary" />
                  <span className="text-lg font-semibold">{busy ? "Envoi en cours…" : documents.length > 0 ? "Ajouter un autre fichier" : "Choisir le fichier PDF"}</span>
                  <span className="text-sm text-muted-foreground">Touchez ici, ou déposez le fichier dans ce cadre</span>
                  <span className="text-sm text-muted-foreground">Le premier fichier est le texte complet, les suivants sont des annexes.</span>
                </button>
                {errors.document && <p className="text-sm text-destructive" role="alert">{errors.document}</p>}
                <ul className="flex flex-col gap-2" aria-label="Fichiers ajoutés">
                  {documents.map((doc) => (
                    <li key={doc.document_id} className="flex items-center gap-3 rounded-xl border border-success/30 bg-success/5 p-3">
                      <span className="grid size-9 shrink-0 place-items-center rounded-full bg-success/15 text-success"><Check className="size-5" /></span>
                      <span className="min-w-0 flex-1">
                        <span className="block truncate font-medium">{doc.filename}</span>
                        <span className="block text-sm text-muted-foreground">{doc === mainDocument ? (kind === "PUBLICATION" ? "Article" : "Mémoire") : "Annexe"} · {formatSize(doc.file_size)}</span>
                      </span>
                      <button
                        type="button"
                        aria-label={`Retirer ${doc.filename}`}
                        className="grid size-9 place-items-center rounded-lg text-muted-foreground transition-colors hover:bg-destructive/10 hover:text-destructive"
                        onClick={async () => {
                          await deleteDepotDocument(depotId!, doc.document_id)
                          await existing.refetch()
                        }}
                      >
                        <Trash className="size-[1.1rem]" />
                      </button>
                    </li>
                  ))}
                </ul>
              </>
            )}

            {stepId === "proofs" && (
              <>
                <div>
                  <h2 className="text-xl">
                    Justificatifs <span className="ml-1 rounded-full bg-secondary px-2.5 py-0.5 align-middle text-xs font-semibold text-muted-foreground">Facultatif</span>
                  </h2>
                  <p className="mt-1 text-muted-foreground">
                    Pour l'instant, vous pouvez passer cette étape. Si vous en ajoutez, ils ne sont vus que par vous et notre équipe, jamais en public, et sont effacés 30 jours après la décision.
                  </p>
                </div>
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

            {stepId === "send" && (
              <>
                <h2 className="text-2xl">{readiness.data?.ready ? "Tout est prêt" : readiness.data ? "Il manque encore quelque chose" : "Vérification…"}</h2>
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
                {readiness.data?.ready && (
                  <div ref={rightsBox} className={cn("scroll-mt-24","rounded-2xl border p-4", errors.rights ? "border-destructive bg-destructive/5" : "border-border bg-card")}>
                    <label className="flex items-start gap-3 text-[0.95rem] leading-relaxed">
                      <Checkbox
                        required
                        checked={rightsConfirmed}
                        onCheckedChange={(value) => {
                          setRightsConfirmed(value === true)
                          setErrors({})
                        }}
                        aria-invalid={!!errors.rights}
                        className="mt-0.5 size-5 rounded-[5px]"
                      />
                      <span>
                        {publication
                          ? "Je certifie être l'un des auteurs de cette publication, avoir l'accord de mes coauteurs et de mon unité de recherche pour la déposer et, si elle a déjà paru, avoir le droit de la diffuser."
                          : "Je certifie être l'auteur de ce mémoire, en détenir les droits, et avoir obtenu l'accord de mon encadreur pour le déposer et le mettre en ligne."}
                        <span aria-hidden className="ml-0.5 text-destructive">*</span>
                        <span className="sr-only"> (obligatoire)</span>
                      </span>
                    </label>
                    {errors.rights && <p className="mt-2 text-sm text-destructive" role="alert">{errors.rights}</p>}
                    <p className="mt-3 text-sm text-muted-foreground">
                      Vous restez propriétaire de votre travail.{" "}
                      <Link to="/securite" target="_blank" className="font-medium text-primary underline underline-offset-4">Où il est stocké et comment il est protégé</Link>
                    </p>
                  </div>
                )}
                <dl className="grid gap-3 rounded-2xl border border-border bg-card p-4 text-sm sm:grid-cols-[auto_1fr] sm:gap-x-6">
                  <dt className="text-muted-foreground">Titre</dt>
                  <dd className="font-medium">{form.title}</dd>
                  <dt className="text-muted-foreground">Domaine</dt>
                  <dd className="font-medium">{categoryName ?? "—"}</dd>
                  <dt className="text-muted-foreground">{publication ? "Unité de recherche" : "Établissement"}</dt>
                  <dd className="font-medium">{(publication ? form.research_unit : form.institution) || "—"}</dd>
                  <dt className="text-muted-foreground">{publication ? "Publication" : "Soutenance"}</dt>
                  <dd className="font-medium">{[form.defense_year, form.language, publication ? form.venue : ""].filter(Boolean).join(" · ")}</dd>
                  <dt className="text-muted-foreground">Texte intégral</dt>
                  <dd className="font-medium">{documents.length > 0 ? documents.map((doc) => doc.filename).join(", ") : "Aucun fichier"}</dd>
                  {!publication && (
                    <>
                      <dt className="text-muted-foreground">Justificatifs</dt>
                      <dd className="font-medium">{proofCount > 0 ? `${proofCount} ajouté${proofCount > 1 ? "s" : ""}` : "Aucun pour l'instant"}</dd>
                    </>
                  )}
                </dl>
                {readiness.data?.ready && <p className="text-muted-foreground">Notre équipe relit {publication ? "votre publication" : "votre mémoire"} avant de la publier. Vous serez prévenu par e-mail.</p>}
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
        {step < lastStep ? (
          <Button size="lg" className="flex-1" onClick={next} disabled={busy}>
            {busy ? "…" : stepId === "proofs" && proofCount === 0 ? "Passer cette étape" : "Continuer"}
          </Button>
        ) : (
          <Button size="lg" variant="accent" className="flex-1" onClick={submit} disabled={busy || !readiness.data?.ready}>
            Envoyer pour vérification
          </Button>
        )}
      </div>
    </div>
  )
}
