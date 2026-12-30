# HighErrorRate

- **Severity:** `critical`
- **Expression:** `sum(rate(http_server_requests_seconds_count{status=~"5.."}[5m])) / sum(rate(http_server_requests_seconds_count[5m])) > 0.05`
- **For:** `2m`

## What it means

More than 5% of all HTTP requests handled by `griote-backend` over a 5-minute window returned a `5xx` server error for at least two minutes.

## Why it matters for visitors

Real user actions (loading theses, signing in, uploading documents, saving edits or posting comments) are failing.

## First checks

1. Open Grafana (`Griote - overview`) and check the **Requests per second by status**, **Database pool**, and **Backend logs** panels.
2. Run this Loki query in Grafana Explore to find the failing routes and error references:
   ```logql
   {job="griote-backend"} |= "INTERNAL_ERROR"
   ```
   Broaden if needed:
   ```logql
   {job="griote-backend"} |= "ERROR"
   ```
3. Check the container logs directly if Loki is delayed:
   ```bash
   docker compose -f docker-compose.prod.yml logs --tail=150 griote-backend
   ```

## Likely causes

- Regression introduced by the latest deployment.
- `postgres` or `minio` unreachable, timing out, or out of disk space.
- Saturated HikariCP connection pool (check `ConnectionPoolSaturated`).
- Broken SMTP server or external dependency throwing unhandled exceptions.

## How to fix or mitigate

1. Check whether `PostgresDown`, `ConnectionPoolSaturated`, or `DiskAlmostFull` is also firing and address that first.
2. Note the 6-character error reference logged beside `INTERNAL_ERROR` stack traces to match user reports.
3. If the errors began right after a deployment, roll back using the **Deploy** workflow with the previous commit.
4. If MinIO or Postgres had a temporary glitch, verify they are healthy and watch the 5xx rate drop in Grafana.

## When to escalate

Escalate to the backend maintainer if the 5xx rate does not recover within 10 minutes, if the error points to an application bug, or if a rollback is needed.
