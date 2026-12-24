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
| `prometheus.yml` | what is scraped; the backend on its internal management port (`/actuator/prometheus`) |
| `prometheus-rules.yml` | alerts (availability, capacity, API) |
| `blackbox.yml` | HTTP probe module for the public endpoints |
| `loki.yml` | log storage, seven days of retention |
| `promtail.yml` | reads the `griote-backend` and `griote-frontend` container logs from the Docker socket |
| `grafana/` | provisioned datasources and the overview dashboard |
| `runbooks/` | step-by-step response guides for each alert |

Prometheus evaluates the alerts but nothing delivers them: add an Alertmanager or Grafana
contact point when someone must be paged.

## Alert runbooks

| Alert | Severity | Runbook |
| --- | --- | --- |
| `BackendDown` | critical | [BackendDown.md](runbooks/BackendDown.md) |
| `PostgresDown` | critical | [PostgresDown.md](runbooks/PostgresDown.md) |
| `PublicEndpointDown` | critical | [PublicEndpointDown.md](runbooks/PublicEndpointDown.md) |
| `DiskAlmostFull` | warning | [DiskAlmostFull.md](runbooks/DiskAlmostFull.md) |
| `NodeMemoryHigh` | warning | [NodeMemoryHigh.md](runbooks/NodeMemoryHigh.md) |
| `ConnectionPoolSaturated` | warning | [ConnectionPoolSaturated.md](runbooks/ConnectionPoolSaturated.md) |
| `ContainerRestartingFrequently` | warning | [ContainerRestartingFrequently.md](runbooks/ContainerRestartingFrequently.md) |
| `HighErrorRate` | critical | [HighErrorRate.md](runbooks/HighErrorRate.md) |
| `UnauthorizedSpike` | warning | [UnauthorizedSpike.md](runbooks/UnauthorizedSpike.md) |
| `SlowResponses` | warning | [SlowResponses.md](runbooks/SlowResponses.md) |
| `HighMemoryUsage` | critical | [HighMemoryUsage.md](runbooks/HighMemoryUsage.md) |

## Deployment

`deploy.yml` uploads this folder next to `docker-compose.prod.yml` and starts the stack after
the backend and frontend are healthy. A failure to start it never blocks a release. Set
`GRAFANA_ADMIN_PASSWORD` in the server's `.env`: there is no default.
