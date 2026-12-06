import { BAR_WIDTH, MARK_BARS } from "./markBars"

interface GrioteMarkProps {
  className?: string
}

/** A capital G drawn as a spiral made only of vertical strokes: the voice of the griot, line after line. */
export function GrioteMark({ className }: GrioteMarkProps) {
  return (
    <svg viewBox="0 0 64 64" className={className} fill="var(--accent)" aria-hidden>
      {MARK_BARS.map(([x, y, height]) => (
        <rect key={x + "-" + y} x={x} y={y} width={BAR_WIDTH} height={height} rx={BAR_WIDTH / 2} />
      ))}
    </svg>
  )
}
