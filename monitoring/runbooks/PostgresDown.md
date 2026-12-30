# PostgresDown

- **Severity:** `critical`
- **Expression:** `up{job="postgres"} == 0`
- **For:** `1m`

## What it means

Prometheus cannot scrape `postgres-exporter` (or the exporter lost its target) for more than one minute. Either PostgreSQL stopped, is refusing connections, or `postgres-exporter` itself exited.

## Why it matters for visitors

Every read and write on the platform (accounts, theses, articles, comments, site settings and analytics) lives in PostgreSQL. If the database is down, the API cannot serve requests.

## First checks

1. Open Grafana (`Griote - overview`) and check the **Database pool** and **Backend logs** panels.
2. Run this Loki query in Grafana Explore:
   ```logql
   {job="griote-backend"} |~ "Hikari|PSQLException|Connection refused"
   ```
3. On the server, check both containers and their logs:
   ```bash
   docker compose -f docker-compose.prod.yml ps postgres postgres-exporter
   docker compose -f docker-compose.prod.yml logs --tail=100 postgres
   docker compose -f docker-compose.prod.yml logs --tail=50 postgres-exporter
   ```

## Likely causes

- Disk full on the host (check `DiskAlmostFull`), preventing PostgreSQL from writing WAL files.
- Host memory exhaustion causing the OOM killer to stop `griote-postgres`.
- `postgres-exporter` crashed or lost network connectivity on `griote-internal`.
- Corrupted data directory or unexpected shutdown.

## How to fix or mitigate

1. Check disk space first (`df -h`). Free space before restarting if the disk is full.
2. If only `postgres-exporter` stopped while PostgreSQL is healthy, restart it:
   ```bash
   docker compose -f docker-compose.prod.yml restart postgres-exporter
   ```
3. If `griote-postgres` stopped cleanly or was OOM-killed and disk space is available, restart it and wait for `healthy`:
   ```bash
   docker compose -f docker-compose.prod.yml restart postgres
   docker compose -f docker-compose.prod.yml ps postgres
   ```
4. Never delete the `griote_postgres_data` volume.

## When to escalate

Escalate immediately if PostgreSQL refuses to start, reports WAL or data corruption, or if a restore from the nightly backup is required.
