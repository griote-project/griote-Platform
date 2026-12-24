# HighMemoryUsage

- **Severity:** `critical`
- **Expression:** `sum(jvm_memory_used_bytes{area="heap"}) / sum(jvm_memory_max_bytes{area="heap"}) > 0.85`
- **For:** `2m`

## What it means

The `griote-backend` JVM heap usage has stayed above 85% of its maximum heap size for more than two minutes.

## Why it matters for visitors

Near-full heap triggers heavy garbage collection pauses (making every request slow) and can quickly lead to an `OutOfMemoryError` crash and full API outage.

## First checks

1. Open Grafana (`Griote - overview`) and inspect the **JVM heap used**, **p95 latency**, and **Backend logs** panels.
2. Query Loki for memory or upload errors:
   ```logql
   {job="griote-backend"} |~ "OutOfMemory|GC|ERROR"
   ```
3. Check actual container memory usage on the server:
   ```bash
   docker stats --no-stream griote-backend
   docker compose -f docker-compose.prod.yml logs --tail=100 griote-backend
   ```

## Likely causes

- Concurrent large file uploads or downloads (uploads are read into memory byte arrays before reaching MinIO).
- Unbounded in-memory cache or analytics burst.
- Memory leak introduced by a recent deployment.
- JVM heap limit too small for current traffic.

## How to fix or mitigate

1. Check if **JVM heap used** dropped back after a temporary spike; if it stays pinned above 85%, restart `griote-backend` to restore service:
   ```bash
   docker compose -f docker-compose.prod.yml restart griote-backend
   ```
2. Watch **JVM heap used** after the restart: a steady climb back toward 85% indicates a leak or undersized heap.
3. If the issue started right after a deployment, roll back using the **Deploy** workflow with the previous commit.

## When to escalate

Escalate to the backend maintainer if heap usage climbs back above 85% after a restart, if `OutOfMemoryError` appears in logs, or if the upload path / JVM sizing needs to be adjusted.
