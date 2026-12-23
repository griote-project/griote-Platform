interface ApiErrorShape {
  response?: { data?: { message?: string; code?: string; details?: { field: string; message: string }[] } }
}

/** What the API said went wrong, or the fallback when it said nothing readable. */
export function apiMessage(error: unknown, fallback: string): string {
  return (error as ApiErrorShape)?.response?.data?.message || fallback
}

/** Why an upload failed, in words a depositor can act on: the proxy answers a too-large file with a bare 413. */
export function uploadMessage(error: unknown, fallback: string, limit: string): string {
  const status = (error as { response?: { status?: number } })?.response?.status
  if (status === 413) return `Ce fichier est trop volumineux (${limit} au maximum).`
  if (status === 401) return "Votre session a expiré. Reconnectez-vous puis réessayez."
  if (!(error as { response?: unknown })?.response) return "La connexion a été interrompue pendant l'envoi. Réessayez avec une meilleure connexion."
  return apiMessage(error, fallback)
}

export function apiCode(error: unknown): string | undefined {
  return (error as ApiErrorShape)?.response?.data?.code
}

export function apiDetails(error: unknown): { field: string; message: string }[] | undefined {
  return (error as ApiErrorShape)?.response?.data?.details
}
