# TlsCertificateExpiry

Covers both TLS expiration alerts:

- **`TlsCertificateExpiringSoon`** — Severity: `warning`, Expression: `probe_ssl_earliest_cert_expiry{job="blackbox-public"} - time() < 14 * 86400`, For: `1h`
- **`TlsCertificateExpiryCritical`** — Severity: `critical`, Expression: `probe_ssl_earliest_cert_expiry{job="blackbox-public"} - time() < 3 * 86400`, For: `10m`

## What it means

The Blackbox probe reports that the TLS certificate served on `{{ $labels.instance }}` expires in less than 14 days (`warning`) or less than 3 days (`critical`). Let's Encrypt certificates are normally renewed automatically by Traefik well before 14 days remain, so this alert means renewal is failing or stalled.

## Why it matters for visitors

Once the certificate expires, browsers block access to the site and API clients fail TLS verification. Visitors cannot reach Griote at all until a valid certificate is served again.

## First checks

1. Open Grafana (`Griote - overview`) and check the **Days before the certificate expires** panel to see which domain is affected.
2. Check the exact certificate expiry date served right now:
   ```bash
   echo | openssl s_client -servername griote-project.org -connect griote-project.org:443 2>/dev/null | openssl x509 -noout -dates -issuer -subject
   echo | openssl s_client -servername api.griote-project.org -connect api.griote-project.org:443 2>/dev/null | openssl x509 -noout -dates -issuer -subject
   ```
3. Check that DNS still points to the production VPS:
   ```bash
   dig +short A griote-project.org api.griote-project.org
   ```
4. Inspect the Traefik logs for ACME / Let's Encrypt renewal errors:
   ```bash
   docker logs --tail=150 $(docker ps --format '{{.Names}}' | grep -i traefik | head -n 1) 2>&1 | grep -iE "acme|cert|tls|error|challenge"
   ```

## Likely causes

- DNS record changed or temporarily broken, causing the ACME HTTP/TLS challenge to fail.
- Port 80 or 443 blocked by a firewall rule, preventing renewal.
- Let's Encrypt rate limit hit after repeated failed renewal attempts.
- Traefik misconfiguration, stopped container, or full disk preventing ACME storage writes (check `DiskAlmostFull`).
- `traefik-public` network mismatch between Traefik and the Griote containers.

## How to fix or mitigate

1. Fix the root cause shown in the Traefik logs (DNS record, firewall rule on ports 80/443, or disk space).
2. Confirm the Griote routers still carry `certresolver=le`:
   ```bash
   docker compose -f docker-compose.prod.yml ps griote-frontend griote-backend
   ```
3. Once the underlying issue is fixed, restart the Traefik container so it retries renewal, then re-run the `openssl s_client` check above to confirm the new expiry date is well past 14 days.
4. Confirm in Grafana that **Days before the certificate expires** rises back above 14 and the alert clears.

## When to escalate

Escalate immediately to the server administrator if Traefik logs show Let's Encrypt rate limits, DNS/registrar issues, or if the certificate has less than 3 days left (`TlsCertificateExpiryCritical`).
