import { useMemo, useState, type ReactNode } from 'react'
import { useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'

import { AdminCard, AdminPageHeader, StatusBadge } from '@/components/admin'
import { DocumentViewer } from '@/components/admin/DocumentViewer'
import { Archive, Check, CheckCircle, FileText, Fingerprint, Loader2, RotateCcw, XCircle } from '@/components/icons'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { formatDate, formatSize, fullName, institutionTypeLabel, levelLabel } from '@/lib/format'
import { apiMessage } from '@/lib/errors'
import { cn } from '@/lib/utils'
import { archiveDepot, rejectDepot, requestDepotChanges, approveDepot, unarchiveDepot, type ReviewChecks } from '@/services/admin.service'
import { downloadDepotDocument, fetchDepotDocument, fetchDepotProof, getDepotById, getDepotProofs } from '@/services/depot.service'
import type { ProofKind } from '@/types/proof'

const PROOF_LABELS: Record<ProofKind, string> = {
  IDENTITY: "Pièce d'identité",
  ENROLMENT: "Preuve d'inscription",
  WORK: 'Preuve du travail',
}

const CHECKS: { key: keyof ReviewChecks; title: string; hint: string }[] = [
  { key: 'identity_checked', title: 'Identité', hint: "La pièce d'identité correspond à l'auteur." },
  { key: 'proofs_checked', title: 'Inscription', hint: "L'inscription et le travail sont confirmés." },
  { key: 'originality_checked', title: 'Authenticité', hint: 'Le mémoire est bien le travail de son auteur.' },
]

type Decision = 'changes' | 'reject'

interface FileEntry {
  key: string
  label: string
  detail: string
  group: 'Mémoire' | 'Justificatifs'
  filename: string
  fileType?: string
  fileSize?: number
  load: () => Promise<Blob>
  download: () => void
}

function Field({ label, children }: { label: string; children: ReactNode }) {
  if (children === null || children === undefined || children === '' || children === false) return null
  return (
    <div>
      <dt className="text-xs text-muted-foreground">{label}</dt>
      <dd className="mt-0.5 text-sm font-medium">{children}</dd>
    </div>
  )
}

export default function AdminDepotReview() {
  const { id = '' } = useParams()
  const queryClient = useQueryClient()
  const [selected, setSelected] = useState<string | null>(null)
  const [opened, setOpened] = useState<Set<string>>(new Set())
  const [checks, setChecks] = useState<ReviewChecks>({ identity_checked: false, proofs_checked: false, originality_checked: false })
  const [decision, setDecision] = useState<Decision | null>(null)
  const [reason, setReason] = useState('')

  const depotQuery = useQuery({ queryKey: ['admin/depot', id], queryFn: () => getDepotById(id) })
  const proofsQuery = useQuery({ queryKey: ['admin/depot-proofs', id], queryFn: () => getDepotProofs(id), retry: false })
  const depot = depotQuery.data

  const files = useMemo<FileEntry[]>(() => {
    if (!depot) return []
    const documents = (depot.documents ?? []).map<FileEntry>((doc, index) => ({
      key: `doc-${doc.document_id}`,
      label: index === 0 ? 'Texte intégral' : doc.filename.replace(/\.[^.]+$/, ''),
      detail: doc.filename,
      group: 'Mémoire',
      filename: doc.filename,
      fileType: doc.file_type,
      fileSize: doc.file_size,
      load: () => fetchDepotDocument(depot.depot_id, doc.document_id),
      download: () => void downloadDepotDocument(depot.depot_id, doc.document_id).catch(() => toast.error('Le téléchargement a échoué. Réessayez.')),
    }))
    const proofs = (proofsQuery.data ?? []).map<FileEntry>(proof => ({
      key: `proof-${proof.proof_id}`,
      label: PROOF_LABELS[proof.kind] ?? proof.kind,
      detail: proof.filename ?? PROOF_LABELS[proof.kind],
      group: 'Justificatifs',
      filename: proof.filename ?? `${PROOF_LABELS[proof.kind]}.pdf`,
      fileType: proof.file_type,
      fileSize: proof.file_size,
      load: () => fetchDepotProof(depot.depot_id, proof.proof_id),
      download: () => void fetchDepotProof(depot.depot_id, proof.proof_id).then(blob => {
        const url = URL.createObjectURL(blob)
        const link = document.createElement('a')
        link.href = url
        link.download = proof.filename ?? PROOF_LABELS[proof.kind]
        link.click()
        URL.revokeObjectURL(url)
      }),
    }))
    return [...documents, ...proofs]
  }, [depot, proofsQuery.data])

  const current = files.find(file => file.key === (selected ?? files[0]?.key))

  const open = (key: string) => {
    setSelected(key)
    setOpened(previous => new Set(previous).add(key))
  }

  const refresh = () => {
    void queryClient.invalidateQueries({ queryKey: ['admin/depot', id] })
    void queryClient.invalidateQueries({ queryKey: ['depots'] })
  }
  const fail = (error: unknown) => toast.error(apiMessage(error, "L'action a échoué."))

  const approve = useMutation({ mutationFn: () => approveDepot(id, checks), onSuccess: () => { refresh(); toast.success('Mémoire publié') }, onError: fail })
  const archive = useMutation({ mutationFn: () => archiveDepot(id), onSuccess: () => { refresh(); toast.success('Mémoire archivé') }, onError: fail })
  const restore = useMutation({ mutationFn: () => unarchiveDepot(id), onSuccess: () => { refresh(); toast.success('Mémoire remis en ligne') }, onError: fail })
  const decide = useMutation({
    mutationFn: () => (decision === 'reject' ? rejectDepot(id, reason.trim()) : requestDepotChanges(id, reason.trim())),
    onSuccess: () => {
      refresh()
      toast.success(decision === 'reject' ? 'Mémoire refusé' : "Compléments demandés à l'auteur")
      setDecision(null)
      setReason('')
    },
    onError: fail,
  })

  const allChecked = checks.identity_checked && checks.proofs_checked && checks.originality_checked

  if (depotQuery.isLoading) {
    return <div className="grid h-64 place-items-center"><Loader2 className="size-7 animate-spin text-accent" /></div>
  }
  if (!depot) {
    return (
      <div>
        <AdminPageHeader title="Mémoire introuvable" description="Ce dépôt n'existe plus ou a été supprimé." back={{ to: '/admin/depots', label: 'Mémoires' }} photo="library" />
      </div>
    )
  }

  const pending = depot.status === 'PENDING'
  const groups: FileEntry['group'][] = ['Mémoire', 'Justificatifs']

  return (
    <div>
      <AdminPageHeader
        title={depot.title}
        description={`Déposé le ${formatDate(depot.created_at)}${depot.owner ? ` par ${fullName(depot.owner)}` : ''}`}
        photo="library"
        back={{ to: '/admin/depots', label: 'Mémoires' }}
        action={<StatusBadge status={depot.status} />}
      />

      <div className="grid gap-3 lg:grid-cols-[minmax(0,1.5fr)_minmax(22rem,1fr)]">
        <section className="order-1 flex flex-col overflow-hidden rounded-2xl bg-card lg:sticky lg:top-4 lg:h-[calc(100dvh-8.5rem)]">
          <div className="border-b border-border px-3 py-3">
            {files.length === 0 ? (
              <p className="px-1 text-sm text-muted-foreground">Aucun document n'a été déposé.</p>
            ) : (
              <div className="flex flex-col gap-2">
                {groups.map(group => {
                  const list = files.filter(file => file.group === group)
                  if (list.length === 0) return null
                  return (
                    <div key={group} className="flex items-center gap-2">
                      <p className="w-24 shrink-0 text-xs text-muted-foreground">{group}</p>
                      <div className="scrollbar-none flex gap-1.5 overflow-x-auto">
                        {list.map(file => {
                          const active = current?.key === file.key
                          return (
                            <button
                              key={file.key}
                              onClick={() => open(file.key)}
                              className={cn(
                                'flex h-9 shrink-0 items-center gap-2 rounded-full px-3.5 text-sm font-medium transition-colors',
                                active ? 'bg-ink text-white' : 'bg-secondary text-foreground hover:bg-gold-soft',
                              )}
                            >
                              {opened.has(file.key) && !active ? <Check className="size-3.5 text-success" /> : file.group === 'Justificatifs' ? <Fingerprint className="size-3.5" /> : <FileText className="size-3.5" />}
                              {file.label}
                            </button>
                          )
                        })}
                      </div>
                    </div>
                  )
                })}
              </div>
            )}
          </div>
          <div className="min-h-[28rem] flex-1 lg:min-h-0">
            {current ? (
              <DocumentViewer
                key={current.key}
                id={`${id}-${current.key}`}
                filename={current.filename}
                fileType={current.fileType}
                fileSize={current.fileSize}
                load={current.load}
                onDownload={current.download}
              />
            ) : (
              <div className="grid h-full place-items-center px-6 text-center text-sm text-muted-foreground">Rien à afficher pour ce dépôt.</div>
            )}
          </div>
        </section>

        <div className="order-2 space-y-3">
          <AdminCard title="Décision" description={pending ? 'Cochez ce que vous avez vérifié, puis décidez.' : undefined}>
            {pending ? (
              <div className="space-y-4">
                <ul className="space-y-2">
                  {CHECKS.map(check => (
                    <li key={check.key}>
                      <Label className={cn('flex cursor-pointer items-start gap-3 rounded-xl border p-3 transition-colors', checks[check.key] ? 'border-ink bg-secondary' : 'border-border hover:bg-secondary/60')}>
                        <Checkbox checked={checks[check.key]} onCheckedChange={value => setChecks(previous => ({ ...previous, [check.key]: value === true }))} className="mt-0.5" />
                        <span>
                          <span className="block text-sm font-semibold">{check.title}</span>
                          <span className="block text-sm font-normal text-muted-foreground">{check.hint}</span>
                        </span>
                      </Label>
                    </li>
                  ))}
                </ul>
                <Button className="w-full rounded-full" variant="accent" size="lg" disabled={!allChecked || approve.isPending} onClick={() => approve.mutate()}>
                  {approve.isPending ? <Loader2 className="animate-spin" /> : <CheckCircle />} Publier le mémoire
                </Button>
                {!allChecked && <p className="-mt-2 text-center text-xs text-muted-foreground">Les trois vérifications sont nécessaires pour publier.</p>}
                <div className="grid gap-2">
                  <Button variant="outline" className="rounded-full" onClick={() => setDecision('changes')}><RotateCcw /> Demander des compléments</Button>
                  <Button variant="outline" className="rounded-full text-destructive hover:text-destructive" onClick={() => setDecision('reject')}><XCircle /> Refuser</Button>
                </div>
              </div>
            ) : (
              <div className="space-y-3 text-sm">
                {depot.status === 'DRAFT' && <p className="text-muted-foreground">Ce mémoire est encore un brouillon : son auteur ne l'a pas envoyé pour vérification.</p>}
                {depot.status === 'CHANGES_REQUESTED' && <p className="text-muted-foreground">Des compléments ont été demandés à l'auteur. Le mémoire reviendra en vérification quand il aura répondu.</p>}
                {depot.status === 'REJECTED' && <p className="text-muted-foreground">Ce mémoire a été refusé.</p>}
                {depot.status === 'PUBLISHED' && (
                  <>
                    <p className="text-muted-foreground">Ce mémoire est en ligne{depot.published_at ? ` depuis le ${formatDate(depot.published_at)}` : ''}.</p>
                    <Button variant="outline" className="w-full rounded-full" disabled={archive.isPending} onClick={() => archive.mutate()}><Archive /> Archiver</Button>
                  </>
                )}
                {depot.status === 'ARCHIVED' && (
                  <>
                    <p className="text-muted-foreground">Ce mémoire est archivé, il n'est plus visible du public.</p>
                    <Button variant="outline" className="w-full rounded-full" disabled={restore.isPending} onClick={() => restore.mutate()}><RotateCcw /> Remettre en ligne</Button>
                  </>
                )}
                {depot.rejection_reason && (
                  <div className="rounded-xl bg-gold-soft p-3 text-gold-deep">
                    <p className="text-xs font-semibold">Message envoyé à l'auteur</p>
                    <p className="mt-1">{depot.rejection_reason}</p>
                  </div>
                )}
              </div>
            )}
          </AdminCard>

          <AdminCard title="La soumission">
            <dl className="grid grid-cols-2 gap-x-4 gap-y-4">
              <Field label="Type">{depot.kind === "PUBLICATION" ? "Publication de recherche" : "Mémoire de master"}</Field>
              {depot.kind === "PUBLICATION" ? (
                <>
                  <Field label="Année">{depot.defense_year}</Field>
                  <div className="col-span-2"><Field label="Unité de recherche">{depot.research_unit}</Field></div>
                  <Field label="Revue ou conférence">{depot.venue}</Field>
                  <Field label="DOI">{depot.doi}</Field>
                </>
              ) : (
                <>
                  <Field label="Niveau">{levelLabel(depot.level)}</Field>
                  <Field label="Année de soutenance">{depot.defense_year}</Field>
              <div className="col-span-2"><Field label="Établissement">{depot.institution}{depot.institution_type ? <span className="font-normal text-muted-foreground"> · {institutionTypeLabel(depot.institution_type)}</span> : null}</Field></div>
              {depot.discipline && <Field label="Discipline">{depot.discipline}</Field>}
                </>
              )}
              <Field label="Langue">{depot.language}</Field>
              {depot.kind !== "PUBLICATION" && <div className="col-span-2"><Field label="Direction de recherche">{depot.supervisor}</Field></div>}
              {depot.supervisor_email && <div className="col-span-2"><Field label="E-mail de l'encadreur"><a href={`mailto:${depot.supervisor_email}`} className="break-all underline underline-offset-4">{depot.supervisor_email}</a></Field></div>}
              <div className="col-span-2"><Field label="Droits et accord de l'encadreur">{depot.rights_confirmed_at ? `Certifiés le ${formatDate(depot.rights_confirmed_at)}` : 'Non demandés à l\'époque de l\'envoi, ou pas encore envoyé'}</Field></div>
              <Field label="Domaine">{depot.category?.name}</Field>
              <Field label="Documents">{depot.documents?.length ? `${depot.documents.length} (${formatSize(depot.total_size)})` : 'Aucun'}</Field>
            </dl>
            {depot.tags && depot.tags.length > 0 && (
              <div className="mt-4 flex flex-wrap gap-1.5">
                {depot.tags.map(tag => <span key={tag.tag_id} className="rounded-full bg-secondary px-3 py-1 text-xs font-medium">{tag.name}</span>)}
              </div>
            )}
            {depot.description && (
              <div className="mt-5">
                <p className="text-xs text-muted-foreground">Résumé</p>
                <p className="mt-1 text-sm leading-relaxed whitespace-pre-line">{depot.description}</p>
              </div>
            )}
          </AdminCard>

          <AdminCard title="L'auteur et le suivi">
            <dl className="grid grid-cols-2 gap-x-4 gap-y-4">
              <div className="col-span-2"><Field label="Déposé par">{depot.owner ? fullName(depot.owner) : `Compte n° ${depot.owner_id}`}</Field></div>
              <Field label="Déposé le">{formatDate(depot.created_at)}</Field>
              <Field label="Modifié le">{formatDate(depot.updated_at)}</Field>
              <Field label="Publié le">{formatDate(depot.published_at)}</Field>
              <Field label="Lectures et téléchargements">{`${depot.view_count ?? 0} · ${depot.download_count ?? 0}`}</Field>
            </dl>
            <p className="mt-4 text-xs text-muted-foreground">Les justificatifs sont effacés 30 jours après la décision. Ils ne sont lisibles que par l'auteur et l'équipe.</p>
          </AdminCard>
        </div>
      </div>

      <Dialog open={decision !== null} onOpenChange={open => { if (!open) { setDecision(null); setReason('') } }}>
        <DialogContent className="max-w-md">
          <DialogHeader>
            <DialogTitle>{decision === 'reject' ? 'Refuser ce mémoire ?' : 'Demander des compléments'}</DialogTitle>
            <DialogDescription>{decision === 'reject' ? "L'auteur recevra votre message." : "L'auteur recevra votre message et pourra compléter son dépôt."}</DialogDescription>
          </DialogHeader>
          <div className="space-y-1.5">
            <Label htmlFor="decision-reason">Message à l'auteur</Label>
            <Textarea id="decision-reason" value={reason} onChange={event => setReason(event.target.value)} rows={4} placeholder={decision === 'reject' ? 'Expliquez pourquoi le mémoire est refusé.' : 'Dites ce qu\'il faut ajouter ou corriger.'} />
          </div>
          <DialogFooter>
            <Button variant="outline" className="rounded-full" onClick={() => { setDecision(null); setReason('') }}>Annuler</Button>
            <Button className="rounded-full" variant={decision === 'reject' ? 'destructive' : 'accent'} disabled={reason.trim().length < 5 || decide.isPending} onClick={() => decide.mutate()}>
              {decide.isPending ? <Loader2 className="animate-spin" /> : null} {decision === 'reject' ? 'Refuser' : 'Envoyer'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}
