/** When an access token stops working, in milliseconds since 1970, read from its `exp` claim; null if it is not a JWT. */
export function tokenExpiresAt(token: string | null): number | null {
  if (!token) return null
  try {
    const payload = token.split(".")[1]
    if (!payload) return null
    const json = JSON.parse(atob(payload.replace(/-/g, "+").replace(/_/g, "/")))
    return typeof json.exp === "number" ? json.exp * 1000 : null
  } catch {
    return null
  }
}

/** True when the token is dead or will be within `marginMs`; a token that is not a JWT is never "expiring". */
export function isExpiring(token: string | null, marginMs = 0, now = Date.now()): boolean {
  const expiresAt = tokenExpiresAt(token)
  return expiresAt !== null && expiresAt - marginMs <= now
}
