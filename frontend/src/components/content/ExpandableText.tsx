import { useId, useLayoutEffect, useRef, useState } from "react"

import { cn } from "@/lib/utils"

/** A long text that opens on its first lines; the button is there only when something is hidden. */
export function ExpandableText({ text }: { text: string }) {
  const id = useId()
  const paragraph = useRef<HTMLParagraphElement>(null)
  const [open, setOpen] = useState(false)
  const [long, setLong] = useState(false)

  useLayoutEffect(() => {
    const element = paragraph.current
    if (!element || open) return
    const measure = () => setLong(element.scrollHeight > element.clientHeight + 1)
    const observer = new ResizeObserver(measure)
    observer.observe(element)
    return () => observer.disconnect()
  }, [open, text])

  return (
    <div>
      <p id={id} ref={paragraph} className={cn("text-[1.08rem] leading-[1.7] break-words whitespace-pre-line text-foreground/85", !open && "line-clamp-5")}>{text}</p>
      {(long || open) && (
        <button type="button" aria-expanded={open} aria-controls={id} onClick={() => setOpen(!open)} className="mt-2 py-1 font-semibold text-accent underline-offset-4 hover:underline">
          {open ? "Voir moins" : "Voir plus"}
        </button>
      )}
    </div>
  )
}
