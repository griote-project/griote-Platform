# ContainerRestartingFrequently

- **Severity:** `warning`
- **Expression:** `changes(container_start_time_seconds{name=~"griote-.*"}[15m]) > 3`
- **For:** `5m`

## What it means

The container `{{ $labels.name }}` has restarted more than three times in the last 15 minutes, and this condition has persisted for five minutes.

## Why it matters for visitors

Repeated restarts drop active requests, slow down logins and uploads, and can escalate into a full outage when Docker backs off restarting the container.

## First checks

1. Check container status and restart counts on the server:
   ```bash
   docker compose -f docker-compose.prod.yml ps
   ```
2. Read the last logs of the restarting container (for example `griote-backend`, `griote-frontend`, `postgres`, or `minio`):
   ```bash
   docker compose -f docker-compose.prod.yml logs --tail=120 <service>
   ```
3. In Grafana (`Griote - overview`), check the **Backend logs** panel or run:
   ```logql
   {job=~"griote-.*"} |~ "ERROR|Exception|fatal|panic"
   ```

## Likely causes

- Missing or invalid environment variable in `.env` after a deploy (the backend refuses to start without required secrets).
- Failed health check causing restarts or crash on startup.
- Out-of-memory kill (check `NodeMemoryHigh` and `HighMemoryUsage`).
- Failed database migration or unreachable dependency (`postgres`, `minio`).

## How to fix or mitigate

1. Identify the exact error from the container logs before restarting again — blind restarts mask the root cause.
2. If the issue appeared immediately after a deployment, roll back with the **Deploy** workflow using the previous working commit.
3. If an OOM kill caused the loop, check `free -h` and `docker inspect <container> --format '{{.State.OOMKilled}}'`.
4. After fixing the configuration or rolling back, confirm the container stays `running` and `healthy` for several minutes.

## When to escalate

Escalate to the maintainer immediately if the crash loop involves `postgres`, `minio`, or `griote-backend`, or if a rollback is needed.
