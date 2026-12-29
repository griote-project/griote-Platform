import type { IncomingMessage, ServerResponse } from "node:http"
import type { Plugin } from "vite"

/**
 * A stand-in for the backend while the interface is being redesigned: it answers the routes of the
 * previous API contract from memory, so every screen can be reviewed without Docker.
 * Only active when VITE_MOCK_API=1 is set for `pnpm dev`; it never reaches a build.
 */

// The rows mimic whatever shape each route returns; typing them would only duplicate the services' types.
// eslint-disable-next-line @typescript-eslint/no-explicit-any
type Row = Record<string, any>
const now = Date.now()
const day = 86_400_000
const iso = (offset: number) => new Date(now - offset * day).toISOString()

const categories: Row[] = [
  "Génie logiciel", "Web et mobile", "Intelligence artificielle", "Science des données", "Cybersécurité", "Réseaux et télécommunications", "Cloud et DevOps", "Systèmes embarqués et IoT", "Systèmes d'information",
].map((name, i) => ({ category_id: String(i + 1), name, description: "", created_at: iso(300), updated_at: iso(300) }))

const tags: Row[] = ["Afrique", "Open source", "Machine learning", "Python", "Fintech", "Android", "E-santé", "Agritech"].map(
  (name, i) => ({ tag_id: String(i + 1), name, created_at: iso(200), updated_at: iso(200) }),
)

const institutions: Row[] = [
  ["Université de Yaoundé I", "UY1", "PUBLIC"], ["Université de Douala", "UD", "PUBLIC"], ["Université de Buea", "UB", "PUBLIC"],
  ["École Nationale Supérieure Polytechnique de Yaoundé", "ENSPY", "PUBLIC"], ["Université Catholique d'Afrique Centrale", "UCAC", "PRIVATE"],
  ["Institut Universitaire de la Côte", "IUC", "PRIVATE"], ["ICT University", "ICTU", "PRIVATE"],
].map(([name, acronym, type], i) => ({ institution_id: String(i + 1), name, acronym, type, proposed: false, created_at: iso(100), updated_at: iso(100) }))

const people: Row[] = [
  ["Aminata", "Diallo", "USER", "Sénégal"], ["Kwame", "Mensah", "AUTHOR", "Ghana"], ["Fatou", "Ndiaye", "AUTHOR", "Sénégal"], ["Yaovi", "Agbodjan", "AUTHOR", "Togo"],
  ["Mariam", "Traoré", "AUTHOR", "Mali"], ["Brandon", "Kamga", "ADMIN", "Cameroun"], ["Chidi", "Okafor", "USER", "Nigéria"], ["Nadia", "Benali", "AUTHOR", "Maroc"],
].map(([first_name, last_name, role, country], i) => ({
  user_id: String(i + 1), first_name, last_name, email: `${String(first_name).toLowerCase()}.${String(last_name).toLowerCase()}@exemple.org`, role, country,
  is_email_verified: i !== 6, email_verified: i !== 6, created_at: iso(240 - i * 20), bio: "", profile_picture: null,
}))

const depotSeeds: Array<[string, number, string, string, string, string, number, string, string[]]> = [
  ["Détection de la fraude au mobile money par apprentissage automatique", 2, "MASTER", "Université Cheikh Anta Diop", "Intelligence artificielle", "3", 2024, "Pr. Ousmane Sarr", ["3", "5"]],
  ["Architecture en microservices d'un guichet administratif en ligne", 3, "MASTER", "Université Félix Houphouët-Boigny", "Génie logiciel", "1", 2023, "Pr. Marie Koné", ["2", "1"]],
  ["Capteurs connectés pour l'irrigation du mil dans le bassin arachidier", 4, "MASTER", "Université de Thiès", "Systèmes embarqués", "8", 2024, "Pr. Ibrahima Faye", ["8"]],
  ["Reconnaissance vocale du bambara à partir de petits corpus", 5, "MASTER", "Université des Sciences de Bamako", "Traitement du langage", "3", 2022, "Pr. Seydou Keïta", ["3", "1"]],
  ["Application Android hors ligne pour le suivi des soins prénatals", 4, "MASTER", "Université de Lomé", "Développement mobile", "2", 2024, "Dr. Afi Mensah", ["6", "7"]],
  ["Prévision de la charge des mini-réseaux électriques ruraux", 2, "MASTER", "KNUST Kumasi", "Science des données", "4", 2023, "Prof. K. Boateng", ["3", "4"]],
  ["Détection d'intrusions dans le réseau d'une université", 3, "MASTER", "Université de Yaoundé I", "Cybersécurité", "5", 2021, "Pr. Jean-Paul Essomba", ["4", "2"]],
  ["Déploiement continu d'un système d'information universitaire", 8, "MASTER", "Université Mohammed V", "Cloud et DevOps", "7", 2024, "Pr. Leïla Alaoui", ["2"]],
  ["Couverture mobile des zones côtières : mesures et optimisation", 3, "MASTER", "Université Gaston Berger", "Télécommunications", "6", 2022, "Pr. Mamadou Ba", ["1"]],
  ["Gouvernance des données dans les mutuelles de santé", 5, "MASTER", "Université Catholique d'Afrique centrale", "Systèmes d'information", "9", 2023, "Dr. Paul Nkoulou", ["7"]],
]

/** A picture with a few words, where the API draws one. */
function picture(width: number, height: number, lines: string[]): string {
  const text = lines.map((line, i) => `<text x="40" y="${90 + i * 60}" font-family="sans-serif" font-size="${i ? 20 : 34}">${line.replace(/[<&]/g, " ").slice(0, 60)}</text>`).join("")
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}"><rect width="100%" height="100%" fill="#fff"/>${text}</svg>`
}

/** A small but valid PDF, so the reviewer's viewer has something real to open. */
function pdf(title: string, lines: string[]): string {
  const text = [title, ...lines].map((line, i) => `BT /F1 ${i === 0 ? 20 : 12} Tf 56 ${760 - i * 26} Td (${line.normalize("NFD").replace(/[^\x20-\x7E]/g, "").replace(/[()\\]/g, "")}) Tj ET`).join("\n")
  const objects = [
    "<< /Type /Catalog /Pages 2 0 R >>",
    "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>",
    `<< /Length ${text.length} >>\nstream\n${text}\nendstream`,
    "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
  ]
  let out = "%PDF-1.4\n"
  const offsets: number[] = []
  objects.forEach((body, i) => { offsets.push(out.length); out += `${i + 1} 0 obj\n${body}\nendobj\n` })
  const xref = out.length
  out += `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n${offsets.map((o) => `${String(o).padStart(10, "0")} 00000 n \n`).join("")}`
  return `${out}trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF`
}

const proofs: Record<string, Row[]> = {}
const depots: Row[] = depotSeeds.map(([title, owner, level, institution, discipline, category, year, supervisor, tagIds], i) => {
  const o = people[owner - 1]
  return {
    depot_id: String(i + 1), owner_id: String(owner), category_id: category, title, slug: title.toLowerCase().replace(/[^a-z0-9]+/g, "-").slice(0, 60),
    description: `Ce travail étudie ${title.charAt(0).toLowerCase()}${title.slice(1)}. Il s'appuie sur une enquête de terrain, des entretiens et l'analyse de données publiques, puis propose des recommandations pour les décideurs et les chercheurs de la région.`,
    status: i === 8 ? "PENDING" : i === 9 ? "CHANGES_REQUESTED" : "PUBLISHED", level, institution_type: i % 3 === 0 ? "PRIVATE" : "PUBLIC", institution, discipline,
    defense_year: year, language: i === 7 ? "Arabe" : "Français", supervisor, view_count: 120 + i * 37, download_count: 18 + i * 9, total_size: 2_400_000 + i * 310_000,
    published_at: iso(100 - i * 8), created_at: iso(120 - i * 8), updated_at: iso(90 - i * 8), cover_image_url: null, preview_image: null,
    rejection_reason: i === 9 ? "Merci d'ajouter la preuve d'inscription." : null,
    owner: { user_id: o.user_id, first_name: o.first_name, last_name: o.last_name },
    category: categories[Number(category) - 1], tags: tagIds.map((t) => tags[Number(t) - 1]),
    documents: [{ document_id: `d${i + 1}`, depot_id: String(i + 1), owner_id: String(owner), filename: `${title.slice(0, 24)}.pdf`, url: "", file_type: "application/pdf", file_size: 2_400_000 + i * 310_000, file_extension: "pdf", created_at: iso(100 - i * 8), updated_at: iso(100 - i * 8) }],
    verification: i === 8 ? { identity: true, enrolment: false, authenticity: false } : null,
  }
})
for (const depot of depots) {
  const base = { depot_id: depot.depot_id, owner_id: depot.owner_id, url: "", file_type: "application/pdf", file_extension: "pdf", created_at: depot.documents[0].created_at, updated_at: depot.documents[0].created_at }
  // Newest first, as the API gives them.
  depot.documents.unshift(
    { ...base, document_id: `${depot.documents[0].document_id}-a`, filename: "Annexes et questionnaires.pdf", file_size: 640_000 },
    { ...base, document_id: `${depot.documents[0].document_id}-b`, filename: "Resume long.pdf", file_size: 180_000 },
  )
}
// Research publications, by people attached to a research unit rather than a school.
const publicationSeeds: Array<[string, string, string, string, string, number, string]> = [
  ["Détection d'intrusions dans les réseaux IoT agricoles par apprentissage fédéré", "Laboratoire de cybersécurité et réseaux", "10.1000/griote.2024.001", "Revue africaine d'informatique", "1", 2024, "5"],
  ["Un corpus ouvert de swahili pour la reconnaissance vocale", "Centre de recherche en traitement du langage", "", "Conférence RIFAI", "3", 2023, "3"],
  ["Paiement mobile hors connexion : une architecture tolérante aux coupures", "Institut de recherche en systèmes d'information", "10.1000/griote.2022.017", "Journal of African ICT", "4", 2022, "1"],
]
publicationSeeds.forEach(([title, unit, doi, venue, owner, year, category], i) => {
  const o = people[Number(owner) - 1]
  const id = String(depots.length + 1)
  depots.push({
    depot_id: id, owner_id: owner, category_id: category, kind: "PUBLICATION", title, slug: title.toLowerCase().replace(/[^a-z0-9]+/g, "-").slice(0, 60),
    description: `${title}. Les résultats sont présentés avec les données et le code nécessaires pour les reproduire.`, status: "PUBLISHED", research_unit: unit, doi: doi || null, venue,
    defense_year: year, language: i === 1 ? "Anglais" : "Français", view_count: 80 + i * 21, download_count: 12 + i * 5, total_size: 1_800_000, published_at: iso(40 - i * 9), created_at: iso(50 - i * 9), updated_at: iso(30 - i * 9),
    cover_image_url: null, preview_image: null, rejection_reason: null, owner: { user_id: o.user_id, first_name: o.first_name, last_name: o.last_name },
    category: categories[Number(category) - 1], tags: [tags[0], tags[2]],
    documents: [{ document_id: `d${id}`, depot_id: id, owner_id: owner, filename: "publication.pdf", url: "", file_type: "application/pdf", file_size: 1_800_000, file_extension: "pdf", created_at: iso(50 - i * 9) }],
    verification: null,
  })
})
proofs["9"] = [
  { proof_id: 901, kind: "IDENTITY", filename: "carte-identite.pdf", file_type: "application/pdf", file_size: 310_000, created_at: iso(3) },
  { proof_id: 902, kind: "ENROLMENT", filename: "certificat-inscription.pdf", file_type: "application/pdf", file_size: 220_000, created_at: iso(3) },
  { proof_id: 903, kind: "WORK", filename: "attestation-soutenance.pdf", file_type: "application/pdf", file_size: 190_000, created_at: iso(3) },
]

const articleSeeds: Array<[string, string, string, string, number]> = [
  ["Comment rédiger un résumé de mémoire qui donne envie d'être lu", "Cinq gestes simples pour passer de 80 pages à 250 mots.", "education", "1", 6],
  ["Publier son code avec son mémoire", "Licences, dépôt et ce qu'un lecteur doit pouvoir refaire.", "information", "1", 8],
  ["Atelier : publier son premier article scientifique", "Notre session en ligne de novembre, en replay.", "training", "4", 5],
  ["Pourquoi nous vérifions chaque mémoire", "Dans les coulisses de la vérification chez Griote Project.", "other", "1", 4],
  ["Déployer un petit modèle de langue sur un serveur modeste", "Quantification, mémoire et latence : ce qui compte vraiment.", "training", "3", 9],
  ["Sécuriser les comptes d'une application universitaire", "Mots de passe, jetons et journal des connexions.", "information", "5", 7],
  ["Mesurer la couverture mobile avec un téléphone", "Une méthode reproductible pour un quartier entier.", "education", "6", 6],
  ["De la maquette à la production en une semaine", "Intégration continue pour une petite équipe.", "training", "7", 5],
]

const articles: Row[] = articleSeeds.map(([title, subtitle, kind, category, read], i) => ({
  article_id: i + 1, author_id: 6, category_id: Number(category), title, slug: title.toLowerCase().replace(/[^a-z0-9]+/g, "-").slice(0, 50), subtitle, kind,
  content: `<p>${subtitle}</p><h2>Pourquoi c'est important</h2><p>Un bon travail académique ne vaut que s'il est trouvé, compris et réutilisé. Voici ce que nous avons appris en accompagnant des dizaines d'auteurs.</p><h2>Ce que nous recommandons</h2><ul><li>Commencer par la question, pas par la méthode.</li><li>Écrire pour quelqu'un qui n'est pas de votre discipline.</li><li>Relire à voix haute.</li></ul><blockquote>Un mémoire publié est un mémoire qui continue de travailler.</blockquote><p>Vous avez une question ? Écrivez-nous depuis votre espace.</p>`,
  cover_image_url: null, status: i === 3 ? "DRAFT" : "PUBLISHED", read_time_minutes: read, view_count: 300 + i * 80, published_at: iso(3 + i * 11), created_at: iso(8 + i * 11), updated_at: iso(3 + i * 11),
  author: { user_id: 6, first_name: "Brandon", last_name: "Kamga", email: people[5].email }, category: { category_id: Number(category), name: categories[Number(category) - 1].name },
  tags: [{ tag_id: 2, name: "Open source" }],
}))

articles.push({
  ...articles[0], article_id: 90, title: "Préparer sa soutenance à distance", slug: "preparer-sa-soutenance-a-distance",
  subtitle: "Matériel, rythme et questions du jury.", status: "DRAFT", view_count: 0, published_at: null, scheduled_at: iso(-4), created_at: iso(1), updated_at: iso(1),
})

const comments: Row[] = [
  { comment_id: 1, article_id: 1, content: "Très utile, merci. La règle des 250 mots m'a sauvé.", created_at: iso(5), author: { user_id: 2, first_name: "Kwame", last_name: "Mensah" }, reported: false },
  { comment_id: 2, article_id: 1, content: "Pourriez-vous faire le même article pour les mémoires rédigés en arabe ?", created_at: iso(3), author: { user_id: 8, first_name: "Nadia", last_name: "Benali" }, reported: false },
]

const announcements: Row[] = [
  ["Appel à dépôts : session de décembre", "Les mémoires soutenus en 2025 peuvent être déposés jusqu'au 31 décembre. Pensez à préparer vos justificatifs.", true, "PUBLISHED"],
  ["Nouvelle page publique pour les auteurs vérifiés", "Chaque auteur dont le mémoire est accepté dispose désormais d'une page à son nom.", false, "PUBLISHED"],
  ["Webinaire : bien choisir sa revue", "Rendez-vous le 14 décembre à 17 h (GMT) avec trois rédacteurs en chef.", false, "PUBLISHED"],
  ["Maintenance programmée", "La plateforme sera indisponible dimanche entre 2 h et 4 h.", false, "DRAFT"],
  ["Atelier Git et revue de code", "Deux heures en ligne pour préparer le dépôt public de son projet.", false, "PUBLISHED"],
  ["Ouverture des domaines Cloud et IoT", "Deux nouveaux domaines sont proposés pour classer les travaux.", false, "PUBLISHED"],
  ["Rencontre à Yaoundé", "L'équipe échange avec les étudiants en informatique de Ngoa-Ekellé.", false, "PUBLISHED"],
  ["Nouveau : les annonces par e-mail", "Les membres peuvent recevoir les appels à dépôts dès leur parution.", false, "PUBLISHED"],
].map(([title, content, is_featured, status], i) => ({
  announcement_id: i + 1, author_id: 6, title, content: `<p>${content}</p>`, cover_image_url: null, status, is_featured, priority: is_featured ? 10 : 0,
  published_at: status === "PUBLISHED" ? iso(2 + i * 9) : null, archived_at: null, created_at: iso(4 + i * 9), updated_at: iso(2 + i * 9),
  author: { user_id: 6, first_name: "Brandon", last_name: "Kamga" },
}))
announcements.push({
  announcement_id: 90, author_id: 6, title: "Résultats de la session de décembre", content: "<p>La liste des mémoires publiés sera annoncée ici.</p>",
  cover_image_url: null, status: "DRAFT", is_featured: false, priority: 0, published_at: null, scheduled_at: iso(-12), archived_at: null,
  created_at: iso(2), updated_at: iso(2), author: { user_id: 6, first_name: "Brandon", last_name: "Kamga" },
})

/** What the backend's job does every minute. */
function publishDue() {
  for (const item of [...articles, ...announcements]) {
    if (item.scheduled_at && new Date(item.scheduled_at).getTime() <= Date.now()) {
      Object.assign(item, { status: "PUBLISHED", published_at: new Date().toISOString(), scheduled_at: null })
    }
  }
}

function schedule(item: Row, at: unknown): [number, unknown] {
  const when = new Date(String(at)).getTime()
  if (Number.isNaN(when) || when <= Date.now()) return [400, { message: "La date de publication doit être dans le futur." }]
  item.scheduled_at = at
  return [200, item]
}

/** The text fields of a form; the mock keeps neither files nor the tag ids it would have to resolve. */
function fields(body: Row): Row {
  const rest: Row = Object.fromEntries(Object.entries(body).filter(([key]) => key !== "tags" && key !== "cover"))
  if ("is_featured" in rest) rest.is_featured = String(rest.is_featured) === "true"
  return rest
}

const series = (days: number, base: number, spread: number) =>
  Array.from({ length: days }, (_, i) => ({ day: new Date(now - (days - 1 - i) * day).toISOString().slice(0, 10), count: Math.round(base + Math.sin(i / 2.2) * spread + ((i * 7) % 5)) }))
const trend = (days: number, base: number) => ({ trend: series(days, base, base / 2).map(({ day, count }) => ({ date: day, count })) })

const topDepots = () => depots.filter((d) => d.status === "PUBLISHED").slice(0, 5).map((d) => ({ depot_id: Number(d.depot_id), title: d.title, view_count: d.view_count, download_count: d.download_count, category: d.category.name, created_at: d.created_at }))

const badgesOf = (id: string) => ["THESIS", "PUBLICATION"].filter((kind) => depots.some((d) => d.owner_id === id && d.status === "PUBLISHED" && (d.kind ?? "THESIS") === kind))
const withBadges = (row: Row): Row => (row.owner ? { ...row, owner: { ...row.owner, badges: badgesOf(String(row.owner.user_id)) } } : row)

const siteEntries: Row = {}

function route(method: string, path: string, query: URLSearchParams, body: Row, user: Row | null): [number, unknown] {
  const seg = path.split("/").filter(Boolean)
  const [root, a, b] = seg
  const ok = (data: unknown): [number, unknown] => [200, data]
  const find = (list: Row[], key: string, id: string) => list.find((row) => String(row[key]) === id)

  if (root === "seo" && a === "depots") return [200, picture(1200, 630, ["Aperçu", String(find(depots, "depot_id", b)?.title)])]
  if (root === "auth") {
    if (a === "login") {
      const admin = String(body.email ?? "").toLowerCase().includes("admin")
      const found = admin ? people[5] : people[1]
      return ok({ accessToken: admin ? "mock-admin" : "mock-user", user: found, requiresInterfaceSelection: admin })
    }
    if (a === "register") return ok({ message: "Compte créé" })
    if (a === "request-password-reset" || a === "reset-password") return ok({ message: "ok" })
    if (a === "refresh") return user ? ok({ accessToken: user.role === "ADMIN" ? "mock-admin" : "mock-user", user }) : [401, { message: "Non connecté" }]
    return ok({ message: "ok" })
  }

  if (root === "site") {
    if (a === "media") {
      if (method === "GET") return ok({ content: [], page: 1, size: 24, totalElements: 0, totalPages: 0 })
      return [400, { message: "La galerie a besoin du vrai serveur : elle est vide en démonstration." }]
    }
    if (method === "PATCH") {
      for (const [key, value] of Object.entries(body.entries ?? {})) {
        if (value === null) delete siteEntries[key]
        else siteEntries[key] = value
      }
    }
    return ok(siteEntries)
  }

  if (root === "authors") {
    const person = find(people, "user_id", a)
    const badges = person ? badgesOf(person.user_id) : []
    if (!person || badges.length === 0) return [404, { message: "Auteur introuvable" }]
    if (b === "contact") return user ? ok({ message: "Votre message a été envoyé." }) : [401, { message: "Connectez-vous." }]
    const { user_id, first_name, last_name, bio, country, profile_picture, linkedin_url, github_url, website_url } = person
    return ok({ user_id, first_name, last_name, bio, country, profile_picture, linkedin_url, github_url, website_url, email: person.email_public ? person.email : null, contactable: person.contactable ?? true, badges, verified_author: true, member_since: person.created_at })
  }

  if (root === "users") {
    if (a === "me") {
      if (!user) return [401, { message: "Non connecté" }]
      if (method === "PUT") Object.assign(user, body)
      return ok(user)
    }
    if (a === "total-users") return ok({ totalUsers: people.length })
    if (a === "verified-users") return ok({ verifiedUsers: people.filter((p) => p.is_email_verified).length })
    if (!a) {
      if (method === "POST") { const created = { ...body, user_id: String(people.length + 1), created_at: iso(0), is_email_verified: true }; people.push(created); return ok(created) }
      const name = (query.get("name") ?? "").toLowerCase()
      const role = query.get("role")
      const list = people.filter((p) => (!role || p.role === role) && (!name || `${p.first_name} ${p.last_name}`.toLowerCase().includes(name)))
      return ok({ users: list, totalUsers: list.length, totalPages: 1, currentPage: 1 })
    }
    const person = find(people, "user_id", a)
    if (!person) return [404, { message: "Introuvable" }]
    if (b === "role") person.role = body.role
    else if (method === "DELETE") people.splice(people.indexOf(person), 1)
    else if (method === "PUT") Object.assign(person, body)
    return ok(person)
  }

  const crud = (list: Row[], key: string, label: string): [number, unknown] | null => {
    if (!a) {
      if (method === "POST") { const row = { ...body, [key]: String(Date.now()), created_at: iso(0), updated_at: iso(0) }; list.push(row); return ok(row) }
      return ok(list)
    }
    const row = find(list, key, a)
    if (!row) return [404, { message: `${label} introuvable` }]
    if (method === "DELETE") { list.splice(list.indexOf(row), 1); return ok({}) }
    if (method === "PATCH" || method === "PUT") Object.assign(row, body, { proposed: false })
    return ok(row)
  }
  // A member adds what the lists lack: an existing name comes back as it is.
  const propose = (list: Row[], key: string): [number, unknown] => {
    const name = String(body.name ?? "").trim()
    if (name.length < 2) return [400, { message: "Le nom est obligatoire." }]
    const same = list.find((row) => String(row.name).toLowerCase() === name.toLowerCase())
    if (same) return [201, same]
    const row: Row = { [key]: String(Date.now()), name, proposed: true, created_at: iso(0), updated_at: iso(0), ...(key === "institution_id" ? { acronym: null, type: String(body.type ?? "PUBLIC").toUpperCase() } : {}) }
    list.push(row)
    return [201, row]
  }
  if (a === "proposals" && method === "POST") {
    if (root === "categories") return propose(categories, "category_id")
    if (root === "tags") return propose(tags, "tag_id")
    if (root === "institutions") return propose(institutions, "institution_id")
  }
  if (root === "categories") return crud(categories, "category_id", "Catégorie")!
  if (root === "tags") return crud(tags, "tag_id", "Tag")!
  if (root === "institutions") return crud(institutions, "institution_id", "Établissement")!

  if (root === "depots") {
    if (a === "stats") return ok(b === "total-depots" ? { totalDepots: depots.length } : { totalDocuments: depots.length })
    if (!a) {
      if (method === "POST") {
        const row: Row = { depot_id: String(Date.now()), owner_id: user?.user_id ?? "2", status: "DRAFT", created_at: iso(0), updated_at: iso(0), documents: [], tags: [], view_count: 0, download_count: 0, ...body, owner: user ? { user_id: user.user_id, first_name: user.first_name, last_name: user.last_name } : undefined }
        row.category = categories.find((c) => c.category_id === String(body.category_id))
        depots.unshift(row)
        return ok(row)
      }
      const status = query.get("status")
      const asked = query.get("owner_id")
      const owner = asked === "me" ? (user?.user_id ?? "2") : asked
      return ok(depots.filter((d) => (!status || d.status === status) && (!owner || d.owner_id === owner)).map(withBadges))
    }
    const depot = find(depots, "depot_id", a) ?? depots.find((d) => d.slug === a)
    if (!depot) return [404, { message: "Dépôt introuvable" }]
    if (b === "downloadable") { depot.downloadable = body.downloadable; return ok({}) }
    if (b === "documents" && seg[4] === "pages") {
      if (!user) return [401, { message: "Connectez-vous." }]
      return seg[5] ? [200, picture(620, 877, [`Page ${seg[5]}`, String(depot.title), `${user.first_name} ${user.last_name} · membre ${user.user_id}`])] : ok({ count: 12, ratio: 877 / 620 })
    }
    const outsider = depot.downloadable === false && user?.role !== "ADMIN" && user?.user_id !== depot.owner_id
    if (outsider && ["download", "content", "file", "download-ticket"].includes(seg[4])) return [403, { message: "L'auteur n'autorise pas le téléchargement : lisez ce travail en ligne ou écrivez-lui." }]
    if (b === "readiness") {
      const missing: string[] = []
      if (!depot.documents?.length) missing.push("Ajoutez le texte intégral de votre mémoire.")
      return ok({ ready: missing.length === 0, missing })
    }
    if (b === "proofs" && seg[4] === "download") {
      const proof = (proofs[depot.depot_id] ?? []).find((x) => String(x.proof_id) === seg[3])
      return [200, pdf(String(proof?.filename ?? "Justificatif"), ["Justificatif de démonstration.", `Déposant : ${depot.owner?.first_name} ${depot.owner?.last_name}`])]
    }
    if (b === "proofs") {
      const list = (proofs[depot.depot_id] ??= [])
      if (method === "POST") { const row = { proof_id: Date.now(), kind: body.kind, file_type: "application/pdf", file_size: 120_000, created_at: iso(0) }; list.push(row); return [201, row] }
      if (method === "DELETE") { proofs[depot.depot_id] = list.filter((x) => String(x.proof_id) !== seg[3]); return ok({ message: "ok" }) }
      return ok(list)
    }
    if (b === "documents" && seg[4] === "download-ticket") return user ? ok({ ticket: "demo" }) : [401, { message: "Connectez-vous." }]
    if (b === "documents" && method === "POST") { depot.documents.push({ document_id: `d${Date.now()}`, depot_id: depot.depot_id, filename: "memoire.pdf", file_type: "application/pdf", file_size: 2_100_000, file_extension: "pdf", created_at: iso(0) }); return [201, depot] }
    if (b === "documents" && method === "DELETE") { depot.documents = depot.documents.filter((x: Row) => x.document_id !== seg[3]); return ok({ message: "ok" }) }
    if (b === "documents" && (seg[4] === "download" || seg[4] === "content" || (seg[4] === "file" && query.get("ticket") === "demo"))) {
      const doc = depot.documents.find((x: Row) => x.document_id === seg[3])
      return [200, pdf(String(doc?.filename ?? "Document"), [String(depot.title), "", "Extrait de démonstration du document déposé.", "Introduction, problématique, méthode, résultats et conclusion."])]
    }
    if (b === "submit") {
      if (!body.rights_confirmed) return [400, { message: "Confirmez que vous détenez les droits sur ce travail et que vous avez l'accord de votre encadreur." }]
      depot.status = "PENDING"
      depot.rights_confirmed_at = iso(0)
    }
    else if (b === "approve") {
      if (!(body.identity_checked && body.proofs_checked && body.originality_checked)) return [400, { message: "Les trois vérifications doivent être cochées avant de publier." }]
      depot.status = "PUBLISHED"
      depot.published_at = iso(0)
    } else if (b === "request-changes") { depot.status = "CHANGES_REQUESTED"; depot.rejection_reason = body.reason }
    else if (b === "reject") { depot.status = "REJECTED"; depot.rejection_reason = body.reason }
    else if (b === "archive") depot.status = "ARCHIVED"
    else if (b === "unarchive") depot.status = "PUBLISHED"
    else if (method === "DELETE" && !b) { depots.splice(depots.indexOf(depot), 1); return ok({}) }
    else if (method === "PUT") Object.assign(depot, body)
    return ok(withBadges(depot))
  }

  if (root === "articles" || root === "announcements") publishDue()

  if (root === "articles") {
    if (a === "count") return ok({ count: articles.filter((x) => x.status === (query.get("status") ?? x.status)).length })
    if (a === "mine") return ok(articles.filter((x) => x.author_id === Number(user?.user_id ?? 6)))
    if (!a) {
      if (method === "POST") { const row = { article_id: Date.now(), author_id: Number(user?.user_id ?? 6), status: "DRAFT", view_count: 0, created_at: iso(0), updated_at: iso(0), tags: [], ...fields(body) }; articles.unshift(row); return ok(row) }
      const status = query.get("status")
      return ok(articles.filter((x) => !status || x.status === status))
    }
    const article = find(articles, "article_id", a)
    if (!article) return [404, { message: "Article introuvable" }]
    if (b === "comments") {
      const list = comments.filter((c) => c.article_id === article.article_id)
      if (method === "POST") { const row = { comment_id: Date.now(), article_id: article.article_id, content: body.content, created_at: iso(0), author: user ? { user_id: user.user_id, first_name: user.first_name, last_name: user.last_name } : null, reported: false }; comments.push(row); return [201, row] }
      return ok({ content: list.map((c) => ({ ...c, author: c.author && { ...c.author, badges: badgesOf(String(c.author.user_id)) } })), page: 0, size: 100, totalElements: list.length, totalPages: 1 })
    }
    if (b === "schedule") return schedule(article, body.scheduled_at)
    if (b === "unschedule") article.scheduled_at = null
    else if (b === "approve") { article.status = "PUBLISHED"; article.published_at = iso(0); article.scheduled_at = null }
    else if (b === "reject") { article.status = "REJECTED"; article.scheduled_at = null }
    else if (b === "archive") article.status = "ARCHIVED"
    else if (b === "submit") article.status = "PENDING"
    else if (method === "DELETE") { articles.splice(articles.indexOf(article), 1); return ok({}) }
    else if (method === "PATCH") Object.assign(article, fields(body))
    return ok(article)
  }

  if (root === "announcements") {
    if (a === "admin") return ok(announcements)
    if (!a) {
      if (method === "POST") { const row = { announcement_id: Date.now(), author_id: 6, status: "DRAFT", priority: 0, created_at: iso(0), updated_at: iso(0), published_at: null, archived_at: null, cover_image_url: null, ...fields(body) }; announcements.unshift(row); return ok(row) }
      return ok(announcements.filter((x) => x.status === "PUBLISHED"))
    }
    const item = find(announcements, "announcement_id", a)
    if (!item) return [404, { message: "Annonce introuvable" }]
    if (b === "schedule") return schedule(item, body.scheduled_at)
    if (b === "unschedule") item.scheduled_at = null
    else if (b === "publish") { item.status = "PUBLISHED"; item.published_at = iso(0); item.scheduled_at = null }
    else if (b === "archive") { item.status = "ARCHIVED"; item.scheduled_at = null }
    else if (method === "DELETE") { announcements.splice(announcements.indexOf(item), 1); return ok({}) }
    else if (method === "PATCH") Object.assign(item, fields(body))
    return ok(item)
  }

  if (root === "comments") {
    const comment = find(comments, "comment_id", a)
    if (b === "report") return ok({ message: "Merci, la signalisation a été transmise." })
    if (comment && method === "DELETE") { comments.splice(comments.indexOf(comment), 1); return ok({ message: "ok" }) }
    return ok(comments)
  }

  if (root === "stats") {
    const g = a === "users" ? b : `${a}/${b}`
    if (g === "registrations") return ok(trend(Number(query.get("days") ?? 30), 3))
    if (g === "depots/creations") return ok(trend(Number(query.get("days") ?? 30), 2))
    if (g === "depots/top-viewed" || g === "depots/top-downloaded") return ok({ depots: topDepots() })
    if (g === "documents/top-downloaded") return ok({ documents: depots.slice(0, 5).map((d, i) => ({ document_id: i + 1, filename: d.documents[0].filename, file_type: "pdf", download_count: 60 - i * 9, file_size: d.total_size, depot_title: d.title, created_at: d.created_at })) })
    if (g === "depots/by-category") return ok({ categories: categories.map((c) => ({ category_id: Number(c.category_id), name: c.name, count: depots.filter((d) => d.category_id === c.category_id).length })) })
    if (g === "depots/by-tag") return ok({ tags: tags.map((t) => ({ tag_id: Number(t.tag_id), name: t.name, count: depots.filter((d) => d.tags.some((x: Row) => x.tag_id === t.tag_id)).length })) })
    if (g === "depots/by-status") return ok({ statuses: ["PUBLISHED", "PENDING", "CHANGES_REQUESTED", "REJECTED", "DRAFT"].map((status) => ({ status, count: depots.filter((d) => d.status === status).length })) })
    if (g === "by-role") return ok({ roles: ["USER", "AUTHOR", "ADMIN"].map((role) => ({ role, count: people.filter((p) => p.role === role).length })) })
    if (g === "verification-rate") return ok({ totalUsers: people.length, verifiedUsers: people.length - 1, verificationRate: 87.5 })
    if (a === "dashboard") return ok({ totalUsers: people.length, totalDepots: depots.length, totalDocuments: depots.length, categories: categories.map((c) => ({ category_id: Number(c.category_id), name: c.name, count: depots.filter((d) => d.category_id === c.category_id).length })), statuses: ["PUBLISHED", "PENDING", "CHANGES_REQUESTED", "REJECTED", "DRAFT", "ARCHIVED"].map((status) => ({ status, count: depots.filter((d) => d.status === status).length })), roles: ["USER", "AUTHOR", "ADMIN"].map((role) => ({ role, count: people.filter((p) => p.role === role).length })), verificationRate: 87.5, verifiedUsers: people.length - 1, topViewedDepots: topDepots(), topDownloadedDepots: topDepots() })
  }

  if (root === "analytics") {
    const days = Number(query.get("days") ?? 30)
    if (a === "overview") return ok({ downloads24h: 42, downloads24hDelta: 12.5, activeUsers24h: 31, newSignups7d: 14, newSignups7dDelta: -4.2, totalEvents7d: 2380, errorsCount1h: 0 })
    if (a === "series") return ok(series(days, b === "downloads" ? 14 : b === "signups" ? 3 : b === "visitors" ? 45 : b === "views" ? 90 : 60, b === "signups" ? 2 : 20))
    if (a === "geography") return ok([["SN", 410], ["CI", 322], ["CM", 280], ["MA", 190], ["NG", 158], ["GH", 141], ["TG", 120], ["ML", 104], ["FR", 96], ["BF", 71], ["CA", 52], ["BE", 38]].map(([country_code, total_events]) => ({ country_code, total_events, unique_users: Math.round(Number(total_events) / 5), unique_ips: Math.round(Number(total_events) / 4) })))
    if (a === "top" && b === "depots") return ok(depots.slice(0, 5).map((d, i) => ({ depot_id: Number(d.depot_id), title: d.title, download_count: 60 - i * 8, unique_downloaders: 40 - i * 6 })))
    if (a === "top" && b === "articles") return ok(articles.map((x) => ({ article_id: x.article_id, title: x.title, view_count: x.view_count })))
    if (a === "heatmap") return ok(Array.from({ length: 7 * 24 }, (_, i) => ({ day_of_week: Math.floor(i / 24), hour_of_day: i % 24, event_count: Math.max(0, Math.round(20 * Math.sin(((i % 24) - 6) / 4) + (i % 7))) })))
    if (a === "performance") { const hours = Number(query.get("hours") ?? 24); return ok(Array.from({ length: hours }, (_, i) => ({ hour: new Date(now - (hours - 1 - i) * 3_600_000).toISOString(), p50: 40 + (i % 5) * 3, p95: 120 + (i % 7) * 9, p99: 260 + (i % 4) * 20 + (i === hours - 5 ? 380 : 0), request_count: 60 + Math.round(40 * Math.sin((i - 6) / 4) + 40) + (i % 6) * 7 }))) }
    if (a === "errors" && b === "rate") return ok({ errors: 0, http_errors: 3, total_requests: 1840, error_rate: 0.16 })
    if (a === "errors") return ok([{ created_at: iso(0), path: "/api/depots/9999", method: "GET", status_code: "404", response_ms: "12", ip_address: "", country_code: "SN" }, { created_at: iso(0), path: "/api/auth/login", method: "POST", status_code: "401", response_ms: "88", ip_address: "", country_code: "CI" }, { created_at: iso(1), path: "/api/articles/42/comments", method: "POST", status_code: "403", response_ms: "21", ip_address: "", country_code: "CM" }])
    if (a === "funnel") return ok({ signups: 240, logins: 188, uploaders: 41, downloaders: 133 })
    if (a === "cache") return ok(b === "stats" ? { hits: 1200, misses: 90, keys: 34, ksize: 1024, vsize: 20480 } : { flushed: "all" })
  }

  return ok([])
}

function readBody(req: IncomingMessage): Promise<Row> {
  return new Promise((resolve) => {
    const chunks: Buffer[] = []
    req.on("data", (chunk) => chunks.push(chunk))
    req.on("end", () => {
      const raw = Buffer.concat(chunks).toString("utf8")
      const type = req.headers["content-type"] ?? ""
      if (type.includes("application/json")) {
        try { resolve(JSON.parse(raw)) } catch { resolve({}) }
      } else if (type.includes("multipart/form-data")) {
        const fields: Row = {}
        for (const match of raw.matchAll(/name="([^"]+)"\r\n\r\n([\s\S]*?)\r\n--/g)) fields[match[1]] = match[2]
        resolve(fields)
      } else resolve({})
    })
  })
}

export function mockApi(): Plugin {
  return {
    name: "griote-mock-api",
    apply: "serve",
    configureServer(server) {
      server.middlewares.use("/api", async (req: IncomingMessage, res: ServerResponse) => {
        const url = new URL(req.url ?? "/", "http://localhost")
        const token = String(req.headers.authorization ?? "").replace("Bearer ", "")
        const user = token === "mock-admin" ? people[5] : token === "mock-user" ? people[1] : null
        const body = await readBody(req)
        const [status, data] = route(req.method ?? "GET", url.pathname, url.searchParams, body, user)
        res.statusCode = status
        await new Promise((resolve) => setTimeout(resolve, 120))
        if (typeof data === "string") {
          res.setHeader("Content-Type", data.startsWith("<svg") ? "image/svg+xml" : "application/pdf")
          if (url.pathname.endsWith("/file")) res.setHeader("Content-Disposition", 'attachment; filename="memoire.pdf"')
          res.end(data)
          return
        }
        res.setHeader("Content-Type", "application/json")
        res.end(JSON.stringify(data))
      })
    },
  }
}
