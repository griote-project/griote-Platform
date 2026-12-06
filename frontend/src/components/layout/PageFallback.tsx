import { LogoLoader } from "@/components/brand/LogoLoader"

/** Holds the place of the member space or of the back office while their code is on its way. */
export function PageFallback() {
  return <LogoLoader className="min-h-dvh" />
}
