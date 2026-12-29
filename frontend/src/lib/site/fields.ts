/**
 * Every text, link and picture of the public site that the team may change from the back office.
 * The site reads the original values here; the editor reads the labels and where each one shows.
 *
 * - A key names a place for good: renaming it loses the saved value.
 * - In a title, `*words*` puts the words in the accent colour.
 * - A picture is the name of a photo shipped with the site, or the address of one of the library;
 *   a series of pictures holds one per line.
 * - Keys ending in `.url` are web addresses and `.email` e-mail addresses: the API checks them.
 */

export type SiteFieldKind = "text" | "longtext" | "image" | "images" | "link" | "email"

export interface SitePage {
  id: string
  label: string
  /** The address shown in the preview; a page without one is edited from the list only. */
  path?: string
}

export interface SiteField {
  key: string
  page: string
  /** The part of the page, in the order the page shows them. */
  section: string
  label: string
  kind: SiteFieldKind
  /** The original text, link or picture. */
  original: string
  /** May be left empty, which hides the element. */
  optional?: boolean
  max?: number
  hint?: string
}

export const SITE_PAGES: SitePage[] = [
  { id: "home", label: "Accueil", path: "/" },
  { id: "general", label: "Partout", path: "/" },
  { id: "about", label: "Le projet", path: "/a-propos" },
  { id: "board", label: "Bureau exécutif", path: "/a-propos/bureau-executif" },
  { id: "depots", label: "Mémoires", path: "/depots" },
  { id: "publications", label: "Publications", path: "/publications" },
  { id: "articles", label: "Blog", path: "/articles" },
  { id: "news", label: "Annonces", path: "/annonces" },
  { id: "auth", label: "Connexion", path: "/connexion" },
  { id: "legal", label: "Mentions légales", path: "/mentions-legales" },
  { id: "member", label: "Espace membre" },
]

const ACCENT = "Entourez des mots de * pour les mettre en couleur : la recherche *africaine*."

type Extra = Partial<Omit<SiteField, "key" | "page" | "section" | "label" | "kind" | "original">>

const make = (kind: SiteFieldKind, max?: number) =>
  (page: string, section: string, key: string, label: string, original: string, extra: Extra = {}): SiteField =>
    ({ page, section, key, label, kind, original, max, ...extra })

const text = make("text", 120)
const long = make("longtext", 600)
const image = make("image")
const images = make("images")
const link = make("link", 500)
const email = make("email", 200)

const optional: Extra = { optional: true }
const title: Extra = { hint: ACCENT }

const SLIDES = "hero\ngraduation\nresearcher\nlab"

const steps = [
  ["Créez votre compte", "Un e-mail suffit."],
  ["Déposez votre travail", "Le texte intégral et trois justificatifs, que vous seul et l'équipe voyez."],
  ["Nous vérifions", "Identité, inscription et authenticité, puis nous validons."],
  ["Vous êtes publié", "Votre mémoire est en ligne et vous devenez auteur vérifié."],
]

const pillars = [
  ["Préserver", "Trop de recherches en technologies menées sur le continent restent sur une étagère de faculté, sans jamais être lues au-delà du jury. Griote Project leur donne une archive durable et des lecteurs, avec un résumé ouvert à tous et un texte intégral réservé aux membres."],
  ["Innover", "Le griot transmettait la mémoire par la parole ; nous la transmettons aussi par les outils. À partir des travaux déposés, nous construisons Griote AI et des services ouverts, pensés pour nos langues, nos disciplines et nos réalités, afin que la recherche africaine nourrisse les technologies qui en parlent."],
  ["Valoriser", "Valoriser une recherche, c'est lui donner un public, un auteur reconnu et des interlocuteurs. Dès que son premier travail est accepté, un membre devient auteur vérifié : il a sa page publique et peut être contacté par la plateforme. Griote Project tisse aussi des liens entre universités du continent et du monde, pour encourager l'excellence."],
]

export const BOARD_SEATS = 8

const board = [
  { name: "Daniel Ekwel", role: "Président national", photo: "staff-daniel", email: "grioteprojectafrica@gmail.com", linkedin: "https://www.linkedin.com/in/daniel-ekwel" },
  { name: "Idriss Nango", role: "Vice-président", photo: "staff-idriss", email: "", linkedin: "https://www.linkedin.com/in/idriss-nango-706abb253" },
  { name: "Brandon Kamga", role: "Vice-président", photo: "staff-brandon", email: "grioteprojectafrica@gmail.com", linkedin: "https://www.linkedin.com/in/brandon-duclerc-tamwa-kamga/" },
]

const seats = Array.from({ length: BOARD_SEATS }, (_, index) => {
  const person = board[index]
  const n = index + 1
  const section = `Membre ${n}`
  return [
    text("board", section, `board.member.${n}.name`, "Nom", person?.name ?? "", { optional: true, max: 60, hint: "Un membre sans nom n'est pas affiché." }),
    text("board", section, `board.member.${n}.role`, "Fonction", person?.role ?? "", { optional: true, max: 60 }),
    image("board", section, `board.member.${n}.photo`, "Portrait", person?.photo ?? "", { optional: true, hint: "Format vertical, visage dans la moitié haute." }),
    link("board", section, `board.member.${n}.linkedin.url`, "Lien LinkedIn", person?.linkedin ?? "", optional),
    email("board", section, `board.member.${n}.contact.email`, "Adresse e-mail", person?.email ?? "", optional),
  ]
}).flat()

export const SOCIAL_NETWORKS = [
  { id: "linkedin", label: "LinkedIn" },
  { id: "facebook", label: "Facebook" },
  { id: "youtube", label: "YouTube" },
  { id: "instagram", label: "Instagram" },
  { id: "x", label: "X (Twitter)" },
  { id: "tiktok", label: "TikTok" },
  { id: "whatsapp", label: "WhatsApp" },
] as const

export const SITE_FIELDS: SiteField[] = [
  // Home
  text("home", "Bandeau d'accueil", "home.hero.title", "Titre principal", "Valorisons la recherche *tech africaine.*", { ...title, max: 70 }),
  text("home", "Bandeau d'accueil", "home.hero.search", "Texte du champ de recherche", "Explorer les travaux de recherche", { max: 60 }),
  text("home", "Bandeau d'accueil", "home.hero.cta", "Bouton de dépôt", "Déposer", { max: 24 }),
  images("home", "Bandeau d'accueil", "home.hero.photos", "Images qui défilent", SLIDES, { hint: "Elles se succèdent dans cet ordre. Préférez des photos en paysage." }),
  text("home", "Derniers mémoires", "home.shelf.title", "Titre", "Derniers mémoires publiés", { max: 60 }),
  text("home", "Recherche", "home.read.title", "Titre", "Explorer les travaux de recherche.", { max: 70 }),
  long("home", "Recherche", "home.read.text", "Texte", "Par domaine, technologie ou année. Le résumé est ouvert à tous, le texte intégral aux membres.", { max: 220 }),
  text("home", "Recherche", "home.read.cta", "Bouton", "Parcourir les mémoires", { max: 30 }),
  image("home", "Recherche", "home.read.photo", "Image de fond", "library"),
  text("home", "Parcours de dépôt", "home.story.title", "Titre", "Déposez. Nous vérifions.", { max: 50 }),
  ...steps.flatMap(([name, detail], index) => [
    text("home", "Parcours de dépôt", `home.story.${index + 1}.title`, `Étape ${index + 1}`, name, { max: 40 }),
    long("home", "Parcours de dépôt", `home.story.${index + 1}.text`, `Détail de l'étape ${index + 1}`, detail, { max: 140 }),
  ]),
  text("home", "Parcours de dépôt", "home.story.cta", "Bouton", "Déposer mon mémoire", { max: 30 }),
  image("home", "Chiffres", "home.figures.photo", "Image de fond", "dakar"),
  text("home", "Blog et annonces", "home.blog.title", "Titre de la section blog", "Le blog de Griote Project", { max: 60 }),
  text("home", "Blog et annonces", "home.news.title", "Titre de la section annonces", "Annonces", { max: 60 }),
  text("home", "Dernier appel", "home.closing.title", "Titre", "Votre recherche mérite d'être valorisée.", { max: 80 }),
  image("home", "Dernier appel", "home.closing.photo", "Image de fond", "cta"),

  // Everywhere
  long("general", "Message d'information", "notice.text", "Message affiché sur le site", "", { optional: true, max: 200, hint: "Laissez vide pour n'afficher aucun message." }),
  text("general", "Message d'information", "notice.link.label", "Texte du lien", "", { optional: true, max: 40 }),
  link("general", "Message d'information", "notice.link.url", "Adresse du lien", "", optional),
  long("general", "Pied de page", "footer.tagline", "Phrase sous le logo", "Encourager et valoriser la recherche africaine en technologies.", { max: 160 }),
  text("general", "Pied de page", "footer.motto", "Signature en bas de page", "Fait en Afrique, pour le savoir africain.", { optional: true, max: 80 }),
  email("general", "Contact et réseaux", "footer.contact.email", "Adresse e-mail de l'équipe", "contact@griote-project.org", optional),
  ...SOCIAL_NETWORKS.map(({ id, label }) =>
    link("general", "Contact et réseaux", `social.${id}.url`, `Lien ${label}`, "", {
      optional: true,
      hint: id === "whatsapp" ? "De la forme https://wa.me/2376XXXXXXXX. Sans lien, l'icône n'apparaît pas." : "Sans lien, l'icône n'apparaît pas.",
    }),
  ),
  images("general", "Contenus sans image", "content.fallback.photos", "Images de remplacement", "library\nwriting\ndiscussion\nresearcher\ncampus\ngraduation", { hint: "Utilisées pour les articles et annonces publiés sans image." }),

  // Legal notice; an empty line is not shown
  text("legal", "Éditeur", "legal.publisher.name", "Nom de l'éditeur", "Griote Project", { max: 80 }),
  text("legal", "Éditeur", "legal.publisher.status", "Forme juridique et immatriculation", "", { optional: true, max: 120, hint: "Par exemple : association et son numéro d'enregistrement." }),
  text("legal", "Éditeur", "legal.publisher.address", "Adresse postale", "", { optional: true, max: 120 }),
  text("legal", "Éditeur", "legal.publisher.director", "Responsable de la publication", "", { optional: true, max: 80 }),
  text("legal", "Droit applicable", "legal.law", "Pays dont le droit s'applique", "", { optional: true, max: 60, hint: "Ajoute une phrase aux conditions d'utilisation." }),
  text("legal", "Hébergeur", "legal.host.name", "Nom", "Contabo GmbH", { max: 80 }),
  text("legal", "Hébergeur", "legal.host.address", "Adresse", "Welfenstrasse 22, 81541 Munich, Allemagne", { optional: true, max: 140 }),
  text("legal", "Hébergeur", "legal.host.country", "Pays où sont les données", "France (Union européenne)", { optional: true, max: 80, hint: "À changer si le serveur déménage." }),

  // About
  text("about", "En-tête", "about.hero.title", "Titre de la page", "Le savoir africain mérite sa propre *mémoire.*", { ...title, max: 80 }),
  image("about", "En-tête", "about.hero.photo", "Image de fond", "campus"),
  ...pillars.flatMap(([name, detail], index) => [
    text("about", "Les trois piliers", `about.pillar.${index + 1}.title`, `Pilier ${index + 1}`, name, { max: 40 }),
    long("about", "Les trois piliers", `about.pillar.${index + 1}.text`, `Texte du pilier ${index + 1}`, detail),
  ]),
  text("about", "L'équipe", "about.team.title", "Titre", "Une équipe qui vérifie chaque travail.", { max: 70 }),
  text("about", "L'équipe", "about.team.cta", "Bouton", "Le bureau exécutif", { max: 30 }),
  image("about", "L'équipe", "about.team.photo", "Image", "discussion"),
  text("about", "Dernier appel", "about.closing.title", "Titre", "Votre recherche a sa place ici.", { max: 80 }),
  text("about", "Dernier appel", "about.closing.cta", "Bouton", "Rejoindre Griote Project", { max: 30 }),
  image("about", "Dernier appel", "about.closing.photo", "Image de fond", "graduation"),

  // Executive board
  text("board", "En-tête", "board.title", "Titre de la page", "Le bureau exécutif", { max: 60 }),
  long("board", "En-tête", "board.description", "Description", "Celles et ceux qui pilotent le projet et garantissent la qualité de chaque publication.", { max: 200 }),
  image("board", "En-tête", "board.photo", "Image de fond", "dakar"),
  ...seats,

  // Listings
  text("depots", "En-tête", "depots.title", "Titre de la page", "Les mémoires", { max: 60 }),
  long("depots", "En-tête", "depots.description", "Description", "La recherche africaine en technologies, à lire et à faire connaître.", { max: 200 }),
  image("depots", "En-tête", "depots.photo", "Image de fond", "campus"),
  image("depots", "Page d'un mémoire", "depots.detail.photo", "Image de fond", "campus"),
  text("publications", "En-tête", "publications.title", "Titre de la page", "Les publications", { max: 60 }),
  long("publications", "En-tête", "publications.description", "Description", "Les articles et travaux de recherche des laboratoires et centres de recherche africains en technologies.", { max: 200 }),
  image("publications", "En-tête", "publications.photo", "Image de fond", "campus"),
  text("articles", "En-tête", "articles.title", "Titre de la page", "Le blog", { max: 60 }),
  long("articles", "En-tête", "articles.description", "Description", "Écrit par l'équipe de Griote Project pour celles et ceux qui font de la recherche en technologies.", { max: 200 }),
  image("articles", "En-tête", "articles.photo", "Image de fond", "writing"),
  text("news", "En-tête", "news.title", "Titre de la page", "Annonces", { max: 60 }),
  long("news", "En-tête", "news.description", "Description", "Appels à dépôts, événements, changements sur la plateforme.", { max: 200 }),
  image("news", "En-tête", "news.photo", "Image de fond", "graduation"),

  // Sign-in and member space
  images("auth", "Panneau d'image", "auth.photos", "Images qui défilent", SLIDES),
  long("auth", "Panneau d'image", "auth.quote.text", "Citation", "En Afrique, quand un vieillard meurt, c'est une *bibliothèque* qui brûle.", { ...title, optional: true, max: 160 }),
  text("auth", "Panneau d'image", "auth.quote.author", "Auteur de la citation", "Amadou Hampâté Bâ", { optional: true, max: 60 }),
  image("member", "En-tête de l'espace membre", "member.photo", "Image de fond", "researcher"),
]

const byKey = new Map(SITE_FIELDS.map((field) => [field.key, field]))

export const fieldByKey = (key: string) => byKey.get(key)

/** The page of the editor that matches an address of the site. */
export const pageOfPath = (path: string) =>
  SITE_PAGES.find((page) => page.path === path && page.id !== "general")
