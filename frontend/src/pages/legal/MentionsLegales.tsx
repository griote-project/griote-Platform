import { Link } from "react-router-dom"

import { usePageMeta } from "@/hooks/usePageMeta"
import { editable } from "@/lib/site/editable"
import { useSite } from "@/lib/site/content"
import { LegalPage, Section, TeamAddress } from "./LegalPage"

export default function MentionsLegales() {
  usePageMeta("Mentions légales — Griote Project", "Qui édite et héberge Griote Project.")
  const t = useSite()
  const line = (key: string, label?: string) =>
    t(key) && (
      <p {...editable(key)}>
        {label && <>{label} : </>}
        {t(key)}
      </p>
    )
  return (
    <LegalPage title="Mentions légales" intro="Qui édite cette plateforme et qui l'héberge.">
      <Section title="Éditeur">
        {line("legal.publisher.name")}
        {line("legal.publisher.status")}
        {line("legal.publisher.address")}
        {line("legal.publisher.director", "Responsable de la publication")}
        <p>
          Contact : <TeamAddress />
        </p>
      </Section>

      <Section title="Hébergeur">
        {line("legal.host.name")}
        {line("legal.host.address")}
        {line("legal.host.country", "Lieu de stockage des données")}
      </Section>

      <Section title="Propriété intellectuelle">
        <p>
          Les mémoires appartiennent à leurs auteurs. Le nom, le logo et les textes de Griote Project ne peuvent pas être repris sans
          autorisation.
        </p>
        <p>
          Les photographies sous licence libre sont créditées sur la page <Link to="/a-propos">À propos</Link>.
        </p>
      </Section>
    </LegalPage>
  )
}
