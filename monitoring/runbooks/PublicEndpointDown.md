# PublicEndpointDown

- **Severity:** `critical`
- **Expression:** `probe_success{job="blackbox-public"} == 0`
- **For:** `2m`

## What it means

The Blackbox probe failed to get an HTTP 2xx response from one of the configured public endpoints (`{{ $labels.instance }}`) for more than two minutes, going through DNS, TLS and the reverse proxy.

## Why it matters for visitors

Visitors cannot reach the public site or the API at all, even if the backend container looks healthy internally.

## First checks

1. Open Grafana (`Griote - overview`) and check the **Public probes** and **Backend up** panels.
2. Run these Loki queries in Grafana Explore:
   ```logql
   {job="griote-frontend"} |= "error"
   {job="griote-backend"} |= "ERROR"
   ```
3. On the server, check the frontend, backend and Blackbox container states:
   ```bash
   docker compose -f docker-compose.prod.yml ps griote-frontend griote-backend blackbox
   docker compose -f docker-compose.prod.yml logs --tail=80 griote-frontend
   ```

## Likely causes

- `griote-frontend` or `griote-backend` is down or unhealthy.
- Shared reverse proxy (Traefik) stopped or lost its `traefik-public` network link.
- Expired or failed TLS certificate renewal.
- DNS change, upstream outage, or firewall rule blocking outbound HTTPS from `griote-blackbox`.

## How to fix or mitigate

1. If **Backend up** is also down, follow the `BackendDown` runbook first.
2. If `griote-frontend` exited or returns 502/504, inspect its logs and restart it:
   ```bash
   docker compose -f docker-compose.prod.yml restart griote-frontend
   ```
3. If both app containers are healthy locally, check the reverse proxy container and verify that DNS and TLS still resolve normally.
4. Check `docker compose -f docker-compose.prod.yml logs --tail=50 blackbox` to rule out a probe-side network issue.

## When to escalate

Escalate to the server administrator if Traefik, DNS, firewall rules, or TLS certificate renewal are involved, or if the endpoint does not recover within 10 minutes.
