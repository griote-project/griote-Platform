import { useId, useState, type ComponentProps, type ReactNode } from "react"

import { Eye, EyeOff, Lock } from "@/components/icons"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { passwordRules } from "@/lib/password"
import { cn } from "@/lib/utils"

interface FieldProps {
  label: string
  hint?: string
  error?: string
  /** Shows the red star: the control itself carries `required`. */
  required?: boolean
  children: (id: string) => ReactNode
}

/** A label above a control, with its hint or its error underneath, wired for screen readers. */
export function Field({ label, hint, error, required, children }: FieldProps) {
  const id = useId()
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id}>
        {label}
        {required && (
          <>
            <span aria-hidden className="ml-0.5 text-destructive">*</span>
            <span className="sr-only"> (obligatoire)</span>
          </>
        )}
      </Label>
      {children(id)}
      {error ? <p className="text-sm text-destructive" role="alert">{error}</p> : hint ? <p className="text-sm text-muted-foreground">{hint}</p> : null}
    </div>
  )
}

/** The shared look of the sign-in and sign-up controls: tall, round, with an icon in front. */
export const authControl = "h-12 rounded-xl pl-11 text-base"

interface IconInputProps extends ComponentProps<"input"> {
  icon: ReactNode
}

export function IconInput({ icon, className, ...props }: IconInputProps) {
  return (
    <div className="relative">
      <span className="pointer-events-none absolute inset-y-0 left-0 grid w-11 place-items-center text-muted-foreground [&_svg]:size-[1.15rem]">{icon}</span>
      <Input className={cn(authControl, className)} {...props} />
    </div>
  )
}

export function PasswordInput({ className, ...props }: Omit<ComponentProps<"input">, "type">) {
  const [shown, setShown] = useState(false)
  return (
    <div className="relative">
      <span className="pointer-events-none absolute inset-y-0 left-0 grid w-11 place-items-center text-muted-foreground"><Lock className="size-[1.15rem]" /></span>
      <Input type={shown ? "text" : "password"} className={cn(authControl, "pr-12", className)} {...props} />
      <button
        type="button"
        onClick={() => setShown((value) => !value)}
        aria-label={shown ? "Masquer le mot de passe" : "Afficher le mot de passe"}
        className="absolute inset-y-0 right-0 grid w-12 place-items-center text-muted-foreground transition-colors hover:text-foreground"
      >
        {shown ? <EyeOff className="size-5" /> : <Eye className="size-5" />}
      </button>
    </div>
  )
}

const strengthLabels = ["Faible", "Faible", "Correct", "Presque", "Solide"]

/** Four bars that fill as the password meets the rules: length, case, digit, symbol. */
export function PasswordStrength({ value }: { value: string }) {
  const score = value ? passwordRules(value).filter(Boolean).length : 0
  return (
    <div className="flex items-center gap-3" aria-live="polite">
      <div className="flex flex-1 gap-1.5" aria-hidden>
        {[1, 2, 3, 4].map((step) => (
          <span key={step} className={cn("h-1 flex-1 rounded-full transition-colors duration-300", score >= step ? (score >= 4 ? "bg-success" : score >= 3 ? "bg-ink" : "bg-accent") : "bg-border")} />
        ))}
      </div>
      <span className="w-16 text-right text-xs text-muted-foreground">{value ? strengthLabels[score] : ""}</span>
    </div>
  )
}

export function FormNotice({ tone = "error", children }: { tone?: "error" | "info"; children: ReactNode }) {
  return (
    <div
      role={tone === "error" ? "alert" : "status"}
      className={cn("rounded-xl border px-4 py-3 text-sm", tone === "error" ? "border-destructive/30 bg-destructive/5 text-destructive" : "border-primary/20 bg-blue-soft text-ink")}
    >
      {children}
    </div>
  )
}
