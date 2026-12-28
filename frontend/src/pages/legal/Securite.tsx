import { Link } from "react-router-dom"

import { usePageMeta } from "@/hooks/usePageMeta"
import { useSite } from "@/lib/site/content"
import { LegalPage, Section, TeamAddress } from "./LegalPage"

/** Every sentence here describes something the platform really does: check it against the server before adding one. */
export default function Securite() {
  usePageMeta("Sécurité et droits d'auteur — Griote Project", "Où sont stockés vos travaux, qui peut les lire, comment ils sont protégés et quels droits vous gardez.")
  const t = useSite()
  const host = t("legal.host.name")
  const country = t("legal.host.country")
  return (
    <LegalPage title="Sécurité et droits d'auteur" intro="Où sont stockés vos travaux, qui peut les lire, comment ils sont protégés et quels droits vous gardez.">
      <Section title="Votre travail reste à vous">
        <ul>
          <li>Déposer ne transfère aucun droit : vous restez propriétaire. Vous nous autorisez seulement à conserver votre travail et à le montrer, sans exclusivité.</li>
          <li>Vous pouvez le publier ailleurs, et demander son retrait à tout moment en écrivant à <TeamAddress />.</li>
          <li>Les lecteurs peuvent le lire et le citer en vous nommant. Le republier, le vendre ou se l'attribuer est interdit.</li>
        </ul>
      </Section>

      <Section title="L'accord de l'encadreur">
        <p>
          Avant chaque envoi, le déposant certifie qu'il détient les droits sur son travail et qu'il a l'accord de son encadreur, ou de ses
          coauteurs et de son unité de recherche pour une publication. Sans cette déclaration, l'envoi est refusé. Sa date est conservée.
        </p>
        <p>
          Il peut aussi indiquer l'adresse e-mail de l'encadreur. C'est facultatif. Seuls le déposant et l'équipe la voient, et elle ne sert
          qu'à vérifier cet accord.
        </p>
      </Section>

      <Section title="Où sont les données">
        <ul>
          <li>Pays : {country || "non précisé"}.</li>
          <li>Hébergeur : {host}, qui fournit la machine. Il n'exploite pas vos travaux.</li>
          <li>Administration : l'équipe de Griote Project, qui gère la plateforme et ses fichiers.</li>
          <li>Les e-mails de la plateforme passent par un prestataire d'envoi, qui peut les traiter dans un autre pays. Vos fichiers ne sont jamais joints à ces messages.</li>
        </ul>
      </Section>

      <Section title="Qui peut lire quoi">
        <ul>
          <li>Tout le monde : le titre, le résumé et la fiche d'un travail en ligne.</li>
          <li>Les membres connectés : son texte intégral. Il n'a pas de lien public et les moteurs de recherche ne le reçoivent pas.</li>
          <li>Vous et l'équipe : un travail pas encore en ligne, l'adresse de l'encadreur et vos justificatifs.</li>
        </ul>
      </Section>

      <Section title="Comment c'est protégé">
        <ul>
          <li>Les échanges avec la plateforme sont chiffrés (HTTPS).</li>
          <li>Les mots de passe sont transformés de façon irréversible : personne ne peut les lire, l'équipe non plus.</li>
          <li>Les textes et les justificatifs sont dans un espace privé, séparé des images du site. La base de données n'est pas accessible depuis Internet.</li>
          <li>Chaque ouverture d'un justificatif est enregistrée. Les justificatifs sont effacés 30 jours après la décision.</li>
          <li>Une sauvegarde est faite chaque nuit et les sept dernières sont gardées.</li>
          <li>Le code de la plateforme est public : chacun peut vérifier son fonctionnement.</li>
        </ul>
      </Section>

      <Section title="Ce que nous ne pouvons pas promettre">
        <p>
          Aucun service en ligne n'est infaillible, et un membre qui lit un texte peut en garder une copie. Conservez toujours vos fichiers,
          et ne déposez pas un travail confidentiel.
        </p>
        <p>
          Si votre travail décrit une invention que vous voulez breveter, renseignez-vous avant de le publier, par exemple auprès de
          l'Organisation africaine de la propriété intellectuelle (OAPI) : une publication peut empêcher d'obtenir un brevet.
        </p>
      </Section>

      <Section title="Un problème, une copie de votre travail ?">
        <p>
          Écrivez à <TeamAddress /> en indiquant la page concernée. Si vos droits ne sont pas respectés, nous retirons le contenu. Voir aussi
          la page <Link to="/confidentialite">Confidentialité</Link> et les <Link to="/cgu">conditions d'utilisation</Link>.
        </p>
      </Section>
    </LegalPage>
  )
}
