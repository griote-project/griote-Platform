# Observability

Technical health only: is the platform up, how fast is it, what does it log. Who uses it
and how comes from the analytics module (`/api/analytics`, admin dashboards), not from here.

Grafana listens on the server's loopback only: `ssh -L 13000:127.0.0.1:13000 <server>`, then
`http://localhost:13000`. Prometheus and Loki are never exposed: Grafana is the only way in.

| Question | Where |
| --- | --- |
| Is the backend or the database up? | `up{job="griote-backend"}`, `up{job="postgres"}` |
| Can a visitor reach the site and the API? | `probe_success{job="blackbox-public"}` |
| Requests per second, error rate, p95 | `http_server_requests_seconds_*` grouped by `uri` and `status` |
| Is the connection pool the bottleneck? | `hikaricp_connections_*`, alert `ConnectionPoolSaturated` |
| JVM memory | `jvm_memory_used_bytes{area="heap"}` |
| VPS CPU, memory, disk | `node_*` (node-exporter) |
| A container restarting in a loop | `container_start_time_seconds` (cAdvisor), alert `ContainerRestartingFrequently` |
| What did the backend log? | Loki: `{job="griote-backend"} \|= "ERROR"` |

## Files

| File | Role |
| --- | --- |
| `prometheus.yml` | what is scraped; the backend on its internal management port (`/actuator/prometheus`), and forwards alerts to `alertmanager:9093` |
| `prometheus-rules.yml` | alerts (availability, capacity, API) |
| `alertmanager.yml` | alert routing by `severity`, inhibition rules and email delivery settings |
| `alertmanager-entrypoint.sh` | injects SMTP settings and `ALERT_EMAIL_TO` from environment variables at startup |
| `blackbox.yml` | HTTP probe module for the public endpoints |
| `loki.yml` | log storage, seven days of retention |
| `promtail.yml` | reads the `griote-backend` and `griote-frontend` container logs from the Docker socket |
| `grafana/` | provisioned datasources and the overview dashboard |

## Alert delivery

Alertmanager delivers alerts on `griote-internal` only (no public port).

- **Primary channel — email:** reuses `MAIL_HOST`, `MAIL_PORT`, `MAIL_USER`, `MAIL_PASSWORD` and `EMAIL_FROM` from `.env`, and sends to `ALERT_EMAIL_TO`. No secret is stored in `monitoring/alertmanager.yml`; `alertmanager-entrypoint.sh` renders `/tmp/alertmanager.yml` with mode `600` when the container starts.
- **Routing:** `severity=critical` sends quickly (`group_wait: 10s`, repeated every `1h`). `severity=warning` groups alerts (`group_wait: 2m`, repeated every `4h`). Both send a resolved notice.
- **Inhibition:** `BackendDown` suppresses `HighErrorRate`, `SlowResponses`, `ConnectionPoolSaturated`, `UnauthorizedSpike` and `HighMemoryUsage`. `PostgresDown` suppresses `ConnectionPoolSaturated`, `HighErrorRate` and `SlowResponses`.
- **Optional Telegram channel:** to add Telegram later, add `ALERT_TELEGRAM_BOT_TOKEN` and `ALERT_TELEGRAM_CHAT_ID` to `.env` and `docker-compose.prod.yml`, extend `alertmanager-entrypoint.sh`, and add a `telegram_configs` entry on the target receiver in `monitoring/alertmanager.yml`.

### Scanners

Robots look for `.env`, `.git` and configuration files on every public server. Five such requests in
fifteen minutes and the API answers `429` to that address (`ScannerFilter`) until they are fifteen minutes old. In Grafana:

```logql
{job="griote-backend"} |= "Scanner blocked"
```

### Test or silence an alert

Send a synthetic test alert from the server:

```bash
docker exec griote-alertmanager amtool --alertmanager.url=http://127.0.0.1:9093 \
  alert add alertname=TestAlert severity=warning instance=manual \
  --annotation=summary="Test Alertmanager"
```

Silence an alert temporarily (for example during maintenance):

```bash
docker exec griote-alertmanager amtool --alertmanager.url=http://127.0.0.1:9093 \
  silence add alertname=BackendDown --duration=30m --author="ops" --comment="Maintenance"
```

List active silences:

```bash
docker exec griote-alertmanager amtool --alertmanager.url=http://127.0.0.1:9093 silence query
```

## Deployment

`deploy.yml` uploads this folder next to `docker-compose.prod.yml` and starts the stack after
the backend and frontend are healthy. A failure to start it never blocks a release. Set
`GRAFANA_ADMIN_PASSWORD` in the server's `.env`: there is no default.

## Try it locally

Start the monitoring stack alongside the local dependencies:

```bash
docker compose -f docker-compose.dev.yml --profile monitoring up -d
```

- Grafana: `http://localhost:13000` (login `admin` / `admin`, dev-only defaults)
- Prometheus targets: `http://localhost:19090/targets`

`monitoring/prometheus.dev.yml` scrapes the backend running on the host (`./mvnw spring-boot:run`,
port `8080`, `/actuator/prometheus`). If you run the backend inside Docker with `--profile app`,
change the backend and blackbox targets in `monitoring/prometheus.dev.yml` to `backend:3000` and
`http://backend:3000/api/categories`.

Call the API a few times (`curl http://localhost:8080/api/categories`) and watch **Griote - overview**
update in Grafana. Stop the stack with:

```bash
docker compose -f docker-compose.dev.yml --profile monitoring down
```
