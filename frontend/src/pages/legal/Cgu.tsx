import { Link } from "react-router-dom"

import { usePageMeta } from "@/hooks/usePageMeta"
import { useSite } from "@/lib/site/content"
import { LegalPage, Section, TeamAddress } from "./LegalPage"

export default function Cgu() {
  usePageMeta("Conditions d'utilisation — Griote Project", "Les règles de Griote Project : compte, dépôt d'un mémoire, lecture et échanges.")
  const law = useSite()("legal.law")
  return (
    <LegalPage title="Conditions d'utilisation" intro="Les règles qui s'appliquent à toute personne qui utilise Griote Project.">
      <Section title="Ce qu'est Griote Project">
        <p>
          Griote Project met en valeur la recherche africaine en technologies : des mémoires de master, un blog et des annonces. Les
          descriptions des mémoires, le blog et les annonces sont ouverts à tous. Le texte intégral des mémoires est réservé aux membres
          connectés.
        </p>
        <p>L'inscription et l'utilisation sont gratuites.</p>
      </Section>

      <Section title="Votre compte">
        <ul>
          <li>Donnez des informations exactes et gardez-les à jour.</li>
          <li>Votre compte est personnel. Gardez votre mot de passe pour vous et prévenez-nous si quelqu'un d'autre a pu y accéder.</li>
          <li>Vous pouvez supprimer votre compte à tout moment depuis votre espace, rubrique Sécurité.</li>
        </ul>
      </Section>

      <Section title="Déposer un mémoire">
        <p>En déposant un mémoire, vous confirmez que :</p>
        <ul>
          <li>vous en êtes l'auteur ou l'autrice, et vous avez l'accord des éventuels coauteurs ;</li>
          <li>votre encadreur est d'accord pour que vous le déposiez et qu'il soit mis en ligne ;</li>
          <li>il a été soutenu ;</li>
          <li>
            vous avez le droit de le diffuser : il ne contient pas d'informations confidentielles d'une entreprise ou d'un établissement
            sans leur autorisation, ni les données personnelles d'autres personnes sans leur accord ;
          </li>
          <li>les justificatifs que vous joignez sont authentiques.</li>
        </ul>
        <p>
          Vous restez propriétaire de votre travail. Vous accordez à Griote Project le droit, gratuit et non exclusif, de le conserver, de
          montrer sa description à tous et de permettre aux membres de lire son texte, et de le télécharger si vous l'autorisez, tant
          qu'il reste sur la plateforme. Pour le retirer, écrivez à <TeamAddress />.
        </p>
      </Section>

      <Section title="Vérification">
        <p>
          Avant de mettre un mémoire en ligne, l'équipe vérifie votre identité, votre inscription et l'authenticité du travail. Elle peut
          vous demander de le compléter, le refuser ou le retirer. Cette vérification ne vaut pas approbation des idées ou des résultats
          qu'il contient.
        </p>
      </Section>

      <Section title="Lire et réutiliser">
        <p>
          Les textes sont à lire et à citer en nommant leur auteur. Les republier, les vendre ou les présenter comme les vôtres est interdit
          sans l'autorisation de leur auteur.
        </p>
      </Section>

      <Section title="Commentaires et messages">
        <p>
          Restez respectueux. Sont interdits les insultes, le harcèlement, les propos illégaux, la publicité non sollicitée et toute
          tentative de nuire à la plateforme. L'équipe peut supprimer un commentaire, retirer un contenu ou fermer un compte qui ne
          respecte pas ces règles.
        </p>
      </Section>

      <Section title="Signaler un contenu">
        <p>
          Si un contenu porte atteinte à vos droits, par exemple un travail copié, écrivez à <TeamAddress /> en indiquant la page concernée
          et la raison. Nous le retirons s'il y a lieu.
        </p>
      </Section>

      <Section title="Disponibilité et responsabilité">
        <p>
          Nous faisons de notre mieux pour que la plateforme reste accessible, sans pouvoir le garantir en permanence. Chaque auteur répond
          du contenu de son travail. Conservez toujours une copie de vos fichiers.
        </p>
      </Section>

      <Section title="Évolution des conditions">
        <p>
          Ces conditions peuvent changer avec la plateforme. La date en haut de page indique la dernière version. Vos données sont traitées
          comme l'explique la page <Link to="/confidentialite">Confidentialité</Link>.
          {law && <> Ces conditions sont soumises au droit du pays suivant : {law}.</>}
        </p>
      </Section>
    </LegalPage>
  )
}
