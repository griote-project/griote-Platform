import { Link } from "react-router-dom"

import { usePageMeta } from "@/hooks/usePageMeta"
import { useSite } from "@/lib/site/content"
import { LegalPage, Section, TeamAddress } from "./LegalPage"

export default function Confidentialite() {
  usePageMeta("Confidentialité — Griote Project", "Ce que Griote Project garde sur vous, pourquoi, pendant combien de temps et quels sont vos droits.")
  const publisher = useSite()("legal.publisher.name")
  return (
    <LegalPage title="Confidentialité" intro="Ce que nous gardons sur vous, pourquoi, pendant combien de temps, et ce que vous pouvez demander.">
      <Section title="Qui est responsable">
        <p>
          {publisher} est responsable des données traitées sur la plateforme. Pour toute question ou demande, écrivez à <TeamAddress />.
        </p>
      </Section>

      <Section title="Ce que vous nous donnez">
        <ul>
          <li>Votre compte : prénom, nom, adresse e-mail et mot de passe. Le mot de passe est chiffré : personne ne peut le lire.</li>
          <li>Votre profil, si vous le remplissez : pays, date de naissance, présentation, liens et photo.</li>
          <li>Vos mémoires : leur description, leurs fichiers, l'établissement, l'année et l'encadrement.</li>
          <li>
            L'adresse e-mail de votre encadreur, si vous la donnez. Prévenez cette personne : l'adresse sert seulement à vérifier son accord,
            et elle peut nous demander de l'effacer.
          </li>
          <li>Vos justificatifs : pièce d'identité, preuve d'inscription et preuve du travail.</li>
          <li>Vos commentaires, vos signalements et les messages que vous envoyez à un auteur.</li>
        </ul>
      </Section>

      <Section title="Ce qui est enregistré quand vous naviguez">
        <p>
          Les pages consultées, les téléchargements, les inscriptions, les connexions et les erreurs, avec l'adresse IP et le type de
          navigateur. Cela sert à protéger la plateforme contre les abus, à la réparer et à connaître sa fréquentation.
        </p>
      </Section>

      <Section title="Qui voit quoi">
        <ul>
          <li>Tout le monde : la description des mémoires en ligne, et la page publique de ceux qui ont un travail en ligne (nom, photo, pays, présentation, liens). Votre adresse e-mail n'y figure que si vous le demandez dans votre profil.</li>
          <li>Les membres connectés : le texte des mémoires en ligne.</li>
          <li>Vous et les administrateurs seulement : vos justificatifs et l'adresse de votre encadreur.</li>
          <li>
            Un auteur à qui vous écrivez reçoit votre message, votre nom et votre adresse e-mail, pour pouvoir vous répondre. La sienne ne
            vous est pas communiquée, sauf s'il a choisi de la montrer. Nous ne conservons pas le texte du message, seulement qui a écrit à qui et quand.
          </li>
        </ul>
        <p>
          Nos prestataires d'hébergement et d'envoi d'e-mails traitent les données pour notre compte. Ils peuvent se trouver hors de votre
          pays : la page <Link to="/securite">Sécurité et droits d'auteur</Link> dit où. Nous ne vendons pas vos données et il n'y a pas de publicité.
        </p>
      </Section>

      <Section title="Combien de temps">
        <ul>
          <li>Justificatifs : effacés 30 jours après la décision sur votre mémoire.</li>
          <li>Adresse IP et type de navigateur : effacés après 90 jours.</li>
          <li>
            Compte, profil, mémoires et commentaires : jusqu'à la suppression de votre compte. Les chiffres de fréquentation restent alors,
            sans lien avec vous.
          </li>
        </ul>
      </Section>

      <Section title="Cookies">
        <p>
          Un seul cookie, nécessaire pour vous garder connecté pendant 30 jours après votre dernière visite. Votre navigateur garde aussi les informations de votre
          session. Aucun cookie publicitaire ni traceur d'un autre site : c'est pourquoi aucun bandeau ne vous demande de les accepter.
        </p>
      </Section>

      <Section title="Vos droits">
        <p>
          Vous pouvez consulter et corriger vos informations depuis votre espace, désactiver les messages de lecteurs, et supprimer votre
          compte avec ses mémoires, leurs fichiers et vos commentaires. Vous pouvez aussi demander une copie de vos données, leur
          rectification ou leur effacement, ou vous opposer à leur traitement, en écrivant à <TeamAddress />. Si notre réponse ne vous
          convient pas, vous pouvez saisir l'autorité de protection des données de votre pays.
        </p>
      </Section>
    </LegalPage>
  )
}
