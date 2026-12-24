# BackendDown

- **Severity:** `critical`
- **Expression:** `up{job="griote-backend"} == 0`
- **For:** `1m`

## What it means

Prometheus cannot scrape `/actuator/prometheus` on the `griote-backend` container's internal management port for more than one minute. Either the process stopped, crashed on startup, or is too blocked to answer.

## Why it matters for visitors

All dynamic pages (theses list, articles, announcements, sign-in, deposits, downloads and the back office) depend on the API. While it is down, visitors see errors or empty content.

## First checks

1. Open Grafana (`Griote - overview`) and check the **Backend up** panel and **Backend logs** panel.
2. Run this Loki query in Grafana Explore:
   ```logql
   {job="griote-backend"} |= "ERROR"
   ```
3. On the server, inspect the container state and recent logs:
   ```bash
   docker compose -f docker-compose.prod.yml ps griote-backend
   docker compose -f docker-compose.prod.yml logs --tail=100 griote-backend
   ```

## Likely causes

- Uncaught exception or out-of-memory kill during a burst or bad request.
- Failed Flyway migration or missing environment variable after a deployment.
- `postgres` or `minio` is unreachable, stalling startup or health checks.
- Container stuck in a restart loop.

## How to fix or mitigate

1. If `postgres` is also down, handle `PostgresDown` first.
2. If logs show a transient hang or OOM, restart the backend:
   ```bash
   docker compose -f docker-compose.prod.yml restart griote-backend
   ```
3. If the failure started right after a deploy, roll back by re-running the **Deploy** workflow with the previous working commit.
4. Wait until `docker compose -f docker-compose.prod.yml ps` reports `griote-backend` as `healthy`.

## When to escalate

Escalate to the maintainer immediately if the container fails to stay healthy after one restart, if logs show a Flyway migration error, or if a rollback is needed.
