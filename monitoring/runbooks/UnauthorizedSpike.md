# UnauthorizedSpike

- **Severity:** `warning`
- **Expression:** `sum(rate(http_server_requests_seconds_count{status=~"401|403"}[5m])) > 0.2`
- **For:** `3m`

## What it means

The backend is returning more than 0.2 `401` or `403` responses per second (12+ per minute) over a 5-minute window for at least three minutes.

## Why it matters for visitors

Two possibilities matter: either someone is probing/scanning protected routes, or legitimate signed-in users are hitting broken auth/token refresh behavior after a change.

## First checks

1. Open Grafana (`Griote - overview`) and check the **Requests per second by status** and **Backend logs** panels.
2. Query Loki for the refused routes (no user content or tokens are logged):
   ```logql
   {job="griote-backend"} |~ "UNAUTHENTICATED|FORBIDDEN"
   ```
3. Check whether the spike hits a single route (for example `/api/auth/refresh` or `/api/users`) or many random paths:
   ```bash
   docker compose -f docker-compose.prod.yml logs --tail=120 griote-backend
   ```

## Likely causes

- Automated scanner or brute-force attempt probing admin or API endpoints.
- Frontend bug or expired/invalid JWT secret change invalidating active member sessions.
- CORS, cookie `Secure`/`SameSite`, or reverse-proxy configuration issue after a deploy.
- Admin permissions misconfigured on a recently added route.

## How to fix or mitigate

1. If the alert started right after a deployment and hits `/api/auth/refresh` or normal user routes, check recent auth/JWT/CORS changes and consider rolling back.
2. If logs show repeated requests to random admin endpoints from scanning traffic, confirm that `SecurityConfig` is rejecting them as expected and monitor whether login throttling (`429`) or error rates rise.
3. Verify the JWT secret was not rotated unintentionally during deployment.

## When to escalate

Escalate to the maintainer and security contact if scanning persists at high volume, if unusual `200` responses appear on admin routes, or if genuine users cannot sign in.
