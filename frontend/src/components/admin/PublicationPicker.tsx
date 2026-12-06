import { AnimatePresence, m } from "motion/react"
import { ScheduleField } from "@/components/admin/ScheduleField"
import { EASE } from "@/components/motion/primitives"
import { RadioGroup, RadioGroupItem } from "@/components/ui/radio-group"
import { cn } from "@/lib/utils"

export type PublicationMode = "keep" | "review" | "now" | "schedule"

export interface PublicationOption {
  value: PublicationMode
  label: string
  hint: string
}

interface PublicationPickerProps {
  options: PublicationOption[]
  value: PublicationMode
  onChange: (mode: PublicationMode) => void
  date: string
  onDateChange: (value: string) => void
}

/** What happens when the form is saved: nothing public yet, online at once, or online at a chosen time. */
export function PublicationPicker({ options, value, onChange, date, onDateChange }: PublicationPickerProps) {
  return (
    <fieldset className="space-y-2">
      <legend className="mb-2 text-sm font-semibold">Publication</legend>
      <RadioGroup value={value} onValueChange={(next) => onChange(next as PublicationMode)} className="gap-1.5">
        {options.map((option) => (
          <label
            key={option.value}
            className={cn(
              "flex cursor-pointer items-start gap-3 rounded-xl border bg-background px-3 py-2.5 transition-colors",
              value === option.value ? "border-accent" : "border-border hover:bg-secondary/60",
            )}
          >
            <RadioGroupItem value={option.value} className="mt-0.5 shrink-0 border-accent text-accent" />
            <span className="min-w-0">
              <span className="block text-sm font-medium">{option.label}</span>
              <span className="block text-xs text-muted-foreground">{option.hint}</span>
            </span>
          </label>
        ))}
      </RadioGroup>
      <AnimatePresence initial={false}>
        {value === "schedule" && (
          <m.div
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: "auto" }}
            exit={{ opacity: 0, height: 0 }}
            transition={{ duration: 0.25, ease: EASE }}
            className="overflow-hidden"
          >
            <div className="rounded-xl border border-border bg-background p-3">
              <ScheduleField value={date} onChange={onDateChange} />
            </div>
          </m.div>
        )}
      </AnimatePresence>
    </fieldset>
  )
}
