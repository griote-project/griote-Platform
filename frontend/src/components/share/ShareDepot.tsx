import { useState, type ComponentType, type SVGProps } from "react"
import { toast } from "sonner"

import { Check, Copy, Facebook, Linkedin, Mail, ShareIos, Telegram, Whatsapp, XLogo } from "@/components/icons"
import { Button } from "@/components/ui/button"
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle, DialogTrigger } from "@/components/ui/dialog"
import { depotPath, sharePicture, shareTargets } from "@/lib/share"
import { cn } from "@/lib/utils"
import type { Depot } from "@/services/admin.service"

const icons: Record<string, ComponentType<SVGProps<SVGSVGElement>>> = {
  WhatsApp: Whatsapp, Facebook, LinkedIn: Linkedin, X: XLogo, Telegram, "E-mail": Mail,
}

interface ShareDepotProps {
  depot: Depot
  /** Only the icon, on a card. */
  compact?: boolean
  className?: string
}

/** Sends the link of a work, showing first what the others will see. */
export function ShareDepot({ depot, compact, className }: ShareDepotProps) {
  const [copied, setCopied] = useState(false)
  const [pictureless, setPictureless] = useState(false)
  const url = `${window.location.origin}${depotPath(depot)}`

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(url)
      setCopied(true)
      window.setTimeout(() => setCopied(false), 2000)
    } catch {
      toast.error("Copie impossible : sélectionnez le lien et copiez-le.")
    }
  }

  return (
    <Dialog>
      <DialogTrigger asChild>
        {compact ? (
          <Button variant="ghost" size="icon" className={cn("size-10 rounded-full text-muted-foreground hover:text-foreground", className)} aria-label={`Partager ${depot.title}`}><ShareIos /></Button>
        ) : (
          <Button variant="outline" size="lg" className={cn("w-full rounded-full", className)}><ShareIos /> Partager</Button>
        )}
      </DialogTrigger>
      <DialogContent
        // Focus on the window itself: on the link, a phone would select it and open its menu.
        onOpenAutoFocus={(event) => {
          event.preventDefault()
          ;(event.currentTarget as HTMLElement).focus()
        }}
        className="outline-none max-h-[92dvh] w-[calc(100%-1.5rem)] max-w-md grid-cols-1 overflow-y-auto rounded-2xl p-5 sm:rounded-2xl"
      >
        <DialogHeader className="pr-8 text-left">
          <DialogTitle className="text-xl">Partager</DialogTitle>
          <DialogDescription>L'aperçu que verront vos contacts.</DialogDescription>
        </DialogHeader>

        {!pictureless && (
          <img src={sharePicture(depot)} alt={`Aperçu : ${depot.title}`} width={1200} height={630} onError={() => setPictureless(true)} className="aspect-[1200/630] w-full rounded-xl border border-border bg-secondary object-cover" />
        )}

        <div className="flex min-w-0 items-center gap-2 rounded-full border border-border py-1 pr-1 pl-4">
          <input readOnly value={url} aria-label="Lien" onFocus={(event) => event.target.select()} className="min-w-0 flex-1 truncate bg-transparent text-base outline-none sm:text-sm" />
          <Button size="sm" className="shrink-0 rounded-full" onClick={copy}>{copied ? <Check /> : <Copy />} {copied ? "Copié" : "Copier"}</Button>
        </div>

        <ul className="grid grid-cols-3 gap-2">
          {shareTargets(depot.title, url).map(({ name, href }) => {
            const Icon = icons[name]
            return (
              <li key={name}>
                <a href={href} target="_blank" rel="noopener noreferrer" className="flex flex-col items-center gap-1.5 rounded-xl p-3 text-sm font-medium transition-colors hover:bg-secondary active:bg-secondary">
                  <span className="grid size-11 place-items-center rounded-full bg-ink text-white"><Icon className="size-5" /></span>
                  {name}
                </a>
              </li>
            )
          })}
        </ul>

        {"share" in navigator && (
          // Closing the phone's own sheet without choosing is no error.
          <Button variant="outline" className="rounded-full" onClick={() => void navigator.share({ title: depot.title, url }).catch(() => undefined)}>Autres applications</Button>
        )}
      </DialogContent>
    </Dialog>
  )
}
