# Griote Platform

The platform of Griote Project, about technology only: members submit their master's theses
(mémoires), which an admin checks by hand against proofs of identity, enrolment and defence; the
platform's team writes a blog readers can comment on and publishes announcements. A member whose
first thesis is accepted becomes a verified author with a public page. Admins review what is
submitted and follow the activity of the platform from a back office.

| | |
| --- | --- |
| `backend/` | REST API: Spring Boot 4, Java 21, PostgreSQL, MinIO |
| `frontend/` | Web app: React, TypeScript, Vite, Tailwind |
| `monitoring/` | Prometheus, Loki and Grafana configuration, see [monitoring/README.md](monitoring/README.md) |

## Run it locally

Requirements: Git, Docker, JDK 21, Node 22 and pnpm. No configuration file is needed.

1. Start PostgreSQL, MinIO and Mailpit:

   ```bash
   docker compose -f docker-compose.dev.yml up -d
   ```

2. Start the API from `backend/`. The web app still calls it on port 3000:

   ```bash
   cd backend
   SERVER_PORT=3000 ./mvnw spring-boot:run
   ```

3. Start the web app from `frontend/`:

   ```bash
   cd frontend
   pnpm install
   pnpm dev
   ```

| What | Where |
| --- | --- |
| Web app | http://localhost:5173 |
| API | http://localhost:3000/api |
| API documentation (development only) | http://localhost:3000/swagger-ui.html |
| Emails sent by the platform | http://localhost:8025 |
| MinIO console | http://localhost:9001 (`minioadmin` / `minioadmin`) |

The `dev` profile creates an administrator (`admin@griote.org` / `Admin2024!`) and two
verified members (`user1@griote.com`, `user2@griote.com`, password `Griote2024!`).

To run the API in a container instead of from the IDE:

```bash
docker compose -f docker-compose.dev.yml --profile app up -d --build
```

## Checks

| Where | Command | What |
| --- | --- | --- |
| `backend/` | `./mvnw test` | unit tests and `@WebMvcTest` slices, no Docker |
| `backend/` | `./mvnw verify` | also the `*IT` suite on PostgreSQL through Testcontainers (Docker) |
| `frontend/` | `pnpm typecheck && pnpm lint` | what CI runs before a build |

## Architecture

The backend is a modular monolith: one package per business capability (`account`, `member`,
`taxonomy`, `depot`, `content`, `analytics`, plus `mail` and `storage`), each split into
`api`, `application`, `domain` and `infra`, with plain SQL and no ORM. The rules, and the test
that enforces them, are in the `design-patterns` skill under `.claude/skills/`.

The frontend still speaks the previous API contract: the backend keeps its routes and JSON
field names until the frontend is migrated.

## Production

Pushing to `main` runs `.github/workflows/deploy.yml`: it builds the missing images
(`brandoniscoding/backend-griote`, `brandoniscoding/frontend-griote`, tagged `sha-<commit>`),
backs the database up, then starts the stack of `docker-compose.prod.yml` behind Traefik.
A rollback is a manual run of the workflow with an earlier commit.

The site answers on `https://griote-project.org` and the API on
`https://api.griote-project.org`; the former `griote-project.lescracks.com` redirects to the site
and `api-griote.lescracks.com` still answers for the links stored before the move. The storage console and Grafana listen on the server's
loopback only (ports 19001 and 13000) and are reached through an SSH tunnel. The Traefik network
is shared with other projects, so the services published on it keep the `griote-` prefix.

On the server, next to the compose file, a `.env` copied from `.env.example` holds every
secret. Nothing in it has a default in production: the backend refuses to start without them.

Two MinIO buckets are used: `MINIO_BUCKET` for covers and pictures, served publicly by the API,
and `MINIO_PRIVATE_BUCKET` for the full text of theses and the proofs, which only the API reads.
The `Backup` workflow keeps seven nightly copies of the database and of the MinIO volume.

The GitHub secrets the workflows read are `VPS_HOST`, `VPS_USER`, `VPS_SSH_KEY`,
`VPS_HOST_FINGERPRINT`, `DOCKER_USERNAME`, `DOCKER_TOKEN` and, to deploy somewhere other than
`/root/griote`, `DEPLOY_PATH`. The `Credentials check` workflow verifies them.

## Contributing

Contributions are welcome, from a typo to a new dashboard. Start with the issues labelled
[`good first issue`](https://github.com/griote-project/griote-Platform/labels/good%20first%20issue)
or [`help wanted`](https://github.com/griote-project/griote-Platform/labels/help%20wanted), and read
[CONTRIBUTING.md](CONTRIBUTING.md): it explains the fork workflow, the commit format and what a
review looks at. Vulnerabilities are reported privately, see [SECURITY.md](SECURITY.md).

## License

Griote Platform is free software, released under the
[GNU Affero General Public License v3.0](LICENSE). In short: you may use, study, modify and share
it, and if you run a modified version as a service for others you must offer them its source code
under the same license. By contributing you agree that your contribution is released under it too.
