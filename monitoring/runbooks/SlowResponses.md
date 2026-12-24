# SlowResponses

- **Severity:** `warning`
- **Expression:** `histogram_quantile(0.95, sum(rate(http_server_requests_seconds_bucket[5m])) by (le)) > 2`
- **For:** `3m`

## What it means

The 95th percentile response time across `griote-backend` HTTP endpoints has exceeded 2 seconds for at least three minutes.

## Why it matters for visitors

On mobile connections, a 2+ second API latency makes pages feel frozen or unresponsive, causing visitors to leave before content loads.

## First checks

1. Open Grafana (`Griote - overview`) and check **p95 latency**, **Slowest routes (p95)**, **Database pool**, and **JVM heap used**.
2. Query Loki for slow or failing database/storage operations:
   ```logql
   {job="griote-backend"} |~ "WARN|ERROR"
   ```
3. Check host CPU/RAM load and running containers on the server:
   ```bash
   docker stats --no-stream
   docker compose -f docker-compose.prod.yml ps
   ```

## Likely causes

- A single expensive route (for example unpaginated list or large document/image upload/download).
- Slow PostgreSQL queries, lock waits, or nightly backup (`pg_dump`) running during peak traffic.
- Saturated HikariCP pool (check `ConnectionPoolSaturated`).
- Heavy JVM garbage collection (check `HighMemoryUsage`) or CPU contention on the shared VPS.

## How to fix or mitigate

1. Identify the offending route from the **Slowest routes (p95)** panel.
2. If `ConnectionPoolSaturated` or `HighMemoryUsage` is also firing, resolve that alert first.
3. If the slowdown is caused by a stuck backend process, restart it cleanly:
   ```bash
   docker compose -f docker-compose.prod.yml restart griote-backend
   ```
4. Record the slow route and time window so a targeted fix (query tuning, caching, or pagination) can be opened.

## When to escalate

Escalate to the backend maintainer if latency stays above 2 seconds outside backup windows, if one endpoint dominates the **Slowest routes (p95)** panel, or if VPS resources are consistently maxed out.
