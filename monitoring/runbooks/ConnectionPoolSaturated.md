# ConnectionPoolSaturated

- **Severity:** `warning`
- **Expression:** `hikaricp_connections_pending > 0`
- **For:** `2m`

## What it means

Backend threads have been waiting for a free PostgreSQL connection from the HikariCP pool (maximum pool size is configured to 20 in production) for more than two minutes.

## Why it matters for visitors

API calls stall behind queued database connections, causing slow page loads, request timeouts and 500 errors even though both services are technically running.

## First checks

1. Open Grafana (`Griote - overview`) and inspect the **Database pool**, **p95 latency**, **Slowest routes (p95)** and **Backend logs** panels.
2. Search Loki for pool timeout messages:
   ```logql
   {job="griote-backend"} |~ "Hikari|Connection is not available|SQLTransientConnectionException"
   ```
3. Check running services and inspect active PostgreSQL queries:
   ```bash
   docker compose -f docker-compose.prod.yml ps griote-backend postgres
   docker compose -f docker-compose.prod.yml logs --tail=80 griote-backend
   ```

## Likely causes

- Slow SQL queries or missing indexes holding connections open.
- Long-running locks, backups (`pg_dump`) or schema migrations competing with traffic.
- Sudden traffic spike exceeding the 20-connection pool.
- Database connection leak or slow storage I/O.

## How to fix or mitigate

1. Check **Slowest routes (p95)** in Grafana to spot which endpoint is holding connections.
2. Inspect PostgreSQL logs for lock waits or slow statements:
   ```bash
   docker compose -f docker-compose.prod.yml logs --tail=100 postgres
   ```
3. If the backend pool is stuck after a transient database glitch, restart `griote-backend`:
   ```bash
   docker compose -f docker-compose.prod.yml restart griote-backend
   ```
4. Do not raise `maximum-pool-size` blindly without checking PostgreSQL `max_connections` and host RAM.

## When to escalate

Escalate to the backend maintainer if the alert repeats under normal traffic, if a specific route stays slow, or if a database lock or index issue needs a code change.
