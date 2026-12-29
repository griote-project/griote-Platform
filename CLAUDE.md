# Griote Platform

Platform of Griote Project, about technology only: members submit their master's theses (mémoires)
as deposits (depots), checked by hand by an admin against proofs; the platform's team writes
the blog (articles) and announcements; admins follow the activity of the platform from a back
office.
Monorepo: `backend/` (Spring Boot 4, Java 21, PostgreSQL, MinIO) and `frontend/` (React SPA,
Vite, TypeScript, Tailwind). The frontend still speaks to the previous API contract: it is
migrated in a later step, so backend work keeps the routes and JSON field names listed in the
`backend-endpoint` skill.

## Layout

- `backend/src/main/java/com/grioteproject/platform/<module>/`: one package per business
  capability (`account`, `member`, `taxonomy`, `depot`, `content`, `analytics`, `site`, `seo`, plus `mail`
  and `storage`). `shared/` holds cross-cutting code only
- `backend/src/main/resources/db/migration/`: Flyway migrations `V{n}__description.sql`
- `frontend/src/`: `pages/`, `components/`, `services/` (every API call), `auth/`, `routes/`,
  `lib/`, `hooks/`
- `docker-compose.dev.yml` (dev), `docker-compose.prod.yml` (prod, deployed by CI), `.env.example`
- `monitoring/`: Prometheus, Loki and Grafana configuration

## Commands

| Where | Command | What |
| --- | --- | --- |
| root | `docker compose -f docker-compose.dev.yml up -d` | PostgreSQL + MinIO for development, no `.env` needed |
| `backend/` | `./mvnw spring-boot:run` | API on :8080, profile `dev` |
| `backend/` | `./mvnw test` | unit tests and `@WebMvcTest` slices, no Docker |
| `backend/` | `./mvnw verify` | also the `*IT` suite on PostgreSQL via Testcontainers (Docker) |
| `frontend/` | `pnpm install`, `pnpm dev` | SPA on :5173 |
| `frontend/` | `pnpm typecheck`, `pnpm lint`, `pnpm build` | the checks CI runs |

Use `pnpm`, never `npm`. Before a commit, the checks of the area you touched must pass:
`./mvnw test` for the backend, `pnpm typecheck && pnpm lint` for the frontend.

## Rules that apply everywhere

- Code, identifiers, file names, branches, commits and comments are in English. French is only
  for what users read: UI text, page content, API error messages, emails
- Comments explain why, never what. No file headers, no generated javadoc, no commented-out code
- The current controllers, DTOs and migrations are the truth; when a document disagrees, the
  code wins and the document gets fixed
- Backend, frontend and infrastructure conventions load from `.claude/rules/` when you work in
  those files

## Git workflow

- Never edit on `main` or `develop`: branch first, off `develop`, without tracking it:
  `git switch -c feature/x --no-track origin/develop` (`fix/`, `docs/`, `chore/` likewise;
  `hotfix/` branches off `main`)
- Commit as you go, in many small atomic commits: one per smallest change that stands alone and
  keeps the build green (a migration, a store method, a DTO, a route, a test, a component, a doc
  section). Never mix backend, frontend and docs, or refactoring and behaviour, in one commit
- Header `type(scope): description` (≤ 100 characters; types
  `feat fix perf refactor docs test build ci chore style revert`), checked by
  `scripts/git/check-commit-msg.sh`
- Never mention Claude, AI or a generation tool in a commit, PR title or PR body
- PRs target `develop` and are rebase-merged with `scripts/git/merge-to-develop.sh <pr>` once
  CI is green, so every atomic commit reaches `develop`. Only the maintainer merges `develop`
  into `main` (merge commit), which deploys. No release branches; `Branch name` CI enforces it
- Deploying never tags: only the maintainer turns production into a version (`vX.Y.Z`) with
  the `Tag a version` workflow. Never create, move or delete a tag yourself
- Once a PR is merged, `scripts/git/prune-branches.sh` removes the local branch
- The step-by-step lives in the `git-workflow` skill; the full policy in `CONTRIBUTING.md`

## Never

- `git push --force`, committing `.env`, hardcoding MinIO keys, the JWT secret or the admin password
- Editing a Flyway migration that is already merged: add the next `V{n}` instead
- Letting a visitor choose their own role at sign-up: accounts are `USER`; `AUTHOR` comes from an
  accepted thesis and `ADMIN` from an admin
- Putting a proof or the full text of a thesis in the public bucket, or logging or returning where a
  proof is stored
- Returning an email token, a password hash or a refresh token in a response body

## Vocabulary

- **Depot**: a deposit by a member, in practice a thesis (title, category, tags, files, plus
  level, institution, defence year, language, supervisor). Master's theses in technology
  only, defended works only. It goes through review: `DRAFT` → `PENDING` → `PUBLISHED`, `REJECTED` or
  `CHANGES_REQUESTED` (the reviewer asks to complete it), then `ARCHIVED`. A published one that
  its author changes becomes a draft again, offline until it is sent back to review
- **Publication**: a depot of kind `PUBLICATION`, a research paper by someone attached to a research
  unit (laboratory, centre, institute), with or without a university: research unit, year, language,
  optional venue and DOI, no level, school or proofs. Same review as a thesis. Not to be confused
  with an article, which is the team's blog
- **Proof**: an identity paper, a proof of enrolment or a proof of the work, attached to a depot.
  Kept in the private bucket, readable by the owner and admins only, erased 30 days after the
  decision (`app.proofs.retention-days`); the author gives consent when adding one. Optional while the
  process is provisional (`app.proofs.required`, false by default)
- **Rights declaration**: what an author ticks at each submission (they hold the rights and have their
  supervisor's agreement, or their co-authors' for a publication). The API refuses a submission without
  it and keeps its date. The supervisor's e-mail is optional, returned to the owner and admins only
- **Verification**: the admin's checklist (identity, enrolment, authenticity) with who decided and
  when; a depot cannot be approved until every check is ticked, and not by its own author
- **Document**: one file of a depot, kept in the private bucket, for signed-in members only: read in the
  page (`/depots/{id}/lire`, the `content` route, not counted) or saved from a ticketed link (counted as
  a download). The oldest PDF is the work itself, the later ones are its annexes. The description of a
  thesis is public, its full text is not
- **Downloadable**: the author's choice, per depot (`downloadable`, true by default). When it is false
  the API refuses the file to everyone but the owner and admins, and serves the pages one by one as
  pictures marked with the reader's name (`…/documents/{id}/pages/{page}`); readers write to the author
- **Address of a depot**: `/depots/{slug}`, the words of its title. A number still works and redirects.
  Its share picture is drawn for it (`/apercu/depots/{id}.jpg`), never the one of the site
- **Verified author**: the role `AUTHOR`, given when a member's first thesis is accepted. A verified
  author, and anyone with a work online, has a public page (`/auteurs/{id}`, `/api/authors/{id}`) and
  can be written to through the platform, unless they turn it off. Their address is on that page only
  if they ask for it (`email_public`, false by default)
- **Badge**: the seal beside a name, earned by a depot that is `PUBLISHED`: orange for a thesis, blue
  for a publication, both overlapping when the person has both. Computed from the depots, never stored
- **Article**: a blog post written by the team (admins) only, with a kind (education, information,
  training, other). Signed-in members comment on it; comments are reported, then deleted by the
  team. Theses have no comments
- **Announcement**: a message from the platform's team, written by an admin: `DRAFT`, `PUBLISHED`,
  `ARCHIVED`, optionally featured
- **Scheduled publication**: an unpublished article (draft or pending) or a draft announcement
  with a date ahead (`scheduled_at`); it keeps its status until a job puts it online, every
  minute. Publishing, rejecting or archiving it by hand drops the date
- **Category**: one field of technology per depot or article, admin-managed and shared; **tag**: free
  words on either; **institution**: the university or school a thesis is defended at (public or
  private, seeded with the schools of Cameroon). A member who does not find their category, tag or
  institution adds it (a few a day, `proposed` until an admin edits or validates it); the back
  office renames or deletes them. A depot keeps the institution name it was filed under
- **Site entry**: one text, link or picture of the public site that an admin changed from the
  back office; the web app owns the keys and their original values, and a key without an entry
  shows the original
- **Library**: the pictures admins keep to use again, on the site or as a cover (a cover gets
  its own copy). A picture the site shows cannot be deleted
- **Analytics event**: one append-only row (view, download, signup, login, upload, API request)
  that the admin dashboards aggregate; its network address and browser are erased after 90 days

## Where to look

- Skills (`.claude/skills/`): `design-patterns` (backend architecture, mandatory for backend
  changes), `backend-endpoint`, `db-migration`, `frontend-page`, `seo-page`, `dev-setup`,
  `git-workflow`, plus UI and motion skills
- Subagents (`.claude/agents/`), each with an evidence-first report format:
  - `feature-planner` plans a feature from the code (read-only) → `feature-builder` builds it
    on a branch, committing as it goes
  - `bug-fixer` reproduces a bug with a failing test, fixes the cause, keeps the test
  - `schema-keeper` writes migrations and adapter changes, and the production checks they need
  - `dependency-upgrader` adopts a dependency bump from its official release notes
  - `architecture-reviewer` reviews a backend branch before a PR (read-only)
  - `release-verifier` checks production after a deployment (read-only, hook-guarded)
- Agent memory lives in `.claude/agent-memory/<agent>/` and is committed: review what agents
  write there like code. Agents that read external content (web pages, server output) keep none
