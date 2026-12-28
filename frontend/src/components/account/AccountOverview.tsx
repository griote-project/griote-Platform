import { Link } from "react-router-dom"
import { useQuery } from "@tanstack/react-query"

import { StatusBadge } from "@/components/brand/StatusBadge"
import { ArrowRight, BadgeCheck, Journal, Upload } from "@/components/icons"
import { Stagger, StaggerItem } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import type { User } from "@/services/auth.service"
import { getMyDepots } from "@/services/depot.service"

export function AccountOverview({ user }: { user: User }) {
  const { data: depots = [] } = useQuery({ queryKey: ["my-depots"], queryFn: getMyDepots })
  const published = depots.filter((depot) => depot.status === "PUBLISHED").length
  const pending = depots.filter((depot) => depot.status === "PENDING").length
  const latest = depots[0]
  const verified = user.role === "AUTHOR" || published > 0

  return (
    <Stagger className="grid gap-4 md:grid-cols-2">
      <StaggerItem className="rounded-2xl bg-primary p-6 text-white md:col-span-2">
        <p className="text-sm text-white/75">Bonjour</p>
        <p className="text-display mt-1 text-3xl">{user.first_name}</p>
        {depots.length === 0 ? (
          <>
            <p className="mt-3 max-w-md text-white/80">Vous n'avez pas encore déposé de mémoire. Commencez par votre travail soutenu le plus récent.</p>
            <Button asChild variant="accent" className="mt-5">
              <Link to="/mon-compte/depot-creation">
                <Upload /> Déposer un mémoire
              </Link>
            </Button>
          </>
        ) : (
          <p className="mt-3 text-white/80">
            {published} mémoire{published > 1 ? "s" : ""} publié{published > 1 ? "s" : ""}, {pending} en vérification.
          </p>
        )}
      </StaggerItem>

      {latest && (
        <StaggerItem className="rounded-2xl border border-border bg-card p-6">
          <p className="mb-3 flex items-center justify-between text-sm text-muted-foreground">
            Dernier dépôt <StatusBadge status={latest.status} />
          </p>
          <p className="text-lg leading-snug font-semibold">{latest.title}</p>
          <Link to="/mon-compte?onglet=memoires" className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-primary">
            Voir mes mémoires <ArrowRight className="size-4" />
          </Link>
        </StaggerItem>
      )}

      <StaggerItem className="flex items-start gap-4 rounded-2xl border border-border bg-card p-6">
        <span className={`grid size-11 shrink-0 place-items-center rounded-xl ${verified ? "bg-success/15 text-success" : "bg-gold-soft text-gold-deep"}`}>
          {verified ? <BadgeCheck className="size-6" /> : <Journal className="size-6" />}
        </span>
        <div>
          <p className="font-semibold">{verified ? "Auteur vérifié" : "Devenir auteur vérifié"}</p>
          <p className="mt-1 text-sm text-muted-foreground">
            {verified ? "Votre page publique est en ligne : les lecteurs peuvent vous écrire par la plateforme." : "Votre premier mémoire accepté vous donne une page publique à votre nom."}
          </p>
          {verified && (
            <Link to={`/auteurs/${user.user_id}`} className="mt-3 inline-flex items-center gap-1.5 text-sm font-semibold text-primary">
              Voir ma page <ArrowRight className="size-4" />
            </Link>
          )}
        </div>
      </StaggerItem>
    </Stagger>
  )
}
