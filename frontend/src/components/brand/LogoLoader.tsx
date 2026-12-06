import { cn } from "@/lib/utils"

import { BAR_WIDTH, MARK_BARS } from "./markBars"

/**
 * The mark of the splash, breathing: what is shown while the code of a page or of the back office is on its way.
 * With `late`, it appears after a beat, so a page that comes at once is not flashed over.
 */
export function LogoLoader({ className, late = false }: { className?: string; late?: boolean }) {
  return (
    <div role="status" className={cn("grid min-h-[60dvh] place-items-center", late && "logo-loader-late", className)}>
      <svg viewBox="0 0 64 64" className="logo-loader size-16 overflow-visible" fill="var(--accent)" aria-hidden>
        {MARK_BARS.map(([x, y, height], index) => (
          <rect key={x + "-" + y} x={x} y={y} width={BAR_WIDTH} height={height} rx={BAR_WIDTH / 2} style={{ "--i": index } as React.CSSProperties} />
        ))}
      </svg>
      <span className="sr-only">Chargement…</span>
    </div>
  )
}
