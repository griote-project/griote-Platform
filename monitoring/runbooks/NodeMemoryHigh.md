# NodeMemoryHigh

- **Severity:** `warning`
- **Expression:** `1 - (node_memory_MemAvailable_bytes / node_memory_MemTotal_bytes) > 0.9`
- **For:** `3m`

## What it means

More than 90% of the server's total RAM is in use (available memory under 10%) for at least three minutes.

## Why it matters for visitors

High memory pressure slows down every response and risks triggering the Linux OOM killer, which can abruptly terminate PostgreSQL, the backend, or other services on the shared host.

## First checks

1. Open Grafana (`Griote - overview`) and check the **JVM heap used** panel for signs of backend growth.
2. On the server, inspect memory usage per container and host totals:
   ```bash
   free -h
   docker stats --no-stream
   ```
3. Check Loki for recent backend errors or GC pressure:
   ```logql
   {job="griote-backend"} |~ "OutOfMemory|ERROR"
   ```

## Likely causes

- JVM heap spike in `griote-backend` (for example, handling many large file uploads concurrently).
- Memory growth in monitoring containers (Prometheus, Loki, Grafana, cAdvisor).
- Another project sharing the same VPS consuming RAM.
- Insufficient host RAM for the combined stack.

## How to fix or mitigate

1. Identify the top consumer from `docker stats --no-stream`.
2. If a Griote container spiked temporarily or leaked memory, restart only that container:
   ```bash
   docker compose -f docker-compose.prod.yml restart <service>
   ```
3. Verify memory returns to a safe level with `free -h`.
4. If the observability stack itself consumes too much memory, coordinate with the maintainer before reducing retention or stopping non-essential exporters.

## When to escalate

Escalate to the server administrator if another project is driving memory usage, if RAM stays above 90% after restarting the offending container, or if the host needs more memory.
