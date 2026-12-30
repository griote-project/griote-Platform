# DiskAlmostFull

- **Severity:** `warning`
- **Expression:** `1 - (node_filesystem_avail_bytes{fstype!~"tmpfs|overlay"} / node_filesystem_size_bytes) > 0.85`
- **For:** `5m`

## What it means

More than 85% of the disk space on `{{ $labels.mountpoint }}` is used for at least five minutes.

## Why it matters for visitors

If the disk hits 100%, PostgreSQL stops accepting writes, MinIO rejects thesis and proof uploads, backups fail, and containers can crash.

## First checks

1. On the server, check overall disk usage and Docker consumption:
   ```bash
   df -h
   docker system df
   ```
2. Check which backup or data directories are largest (without deleting active volumes):
   ```bash
   du -sh /var/lib/docker/volumes/* 2>/dev/null | sort -h | tail -n 10
   ```
3. Check the **Backend logs** panel in Grafana for upload or write errors:
   ```logql
   {job="griote-backend"} |~ "No space left|Disk"
   ```

## Likely causes

- Accumulated old Docker images, build cache or unused containers from this or other projects on the shared server.
- Nightly backup archives not rotating as expected.
- Growing MinIO object storage (`griote_minio_data`) or PostgreSQL data (`griote_postgres_data`).
- Large container logs or Prometheus/Loki retention data.

## How to fix or mitigate

1. Remove only dangling Docker images (safe; leaves running services and named volumes untouched):
   ```bash
   docker image prune -f --filter "until=24h"
   ```
2. Check that backup retention jobs ran cleanly (keep at least the latest copies before cleaning older ones).
3. Never delete `griote_postgres_data` or `griote_minio_data`.
4. Confirm disk usage dropped below 80% with `df -h`.

## When to escalate

Escalate to the server administrator if usage stays above 90% after safe image cleanup, or if growth comes from active databases, thesis files, or another project sharing the VPS.
