# Contributing to Griote

## For external contributors

Thank you for wanting to help. You do not need to be part of the team: anyone can propose a change.

**Find something to do.** Open issues are labelled by area (`area: monitoring`, `area: frontend`…),
by level (`good first issue`, `level: intermediate`, `level: advanced`) and by need (`help wanted`).
Each one says where to look, what "done" means and how to check it. Comment on the issue to claim
it before you start, so two people do not do the same work; a maintainer will assign it to you. If
you want to change something that has no issue, open one first and describe the problem.

**License.** The project is released under the [GNU AGPL v3](LICENSE). By opening a pull request you
agree that your contribution is released under the same license.

**Work from a fork.**

```bash
# once: fork the repository on GitHub, then
git clone git@github.com:<you>/griote-Platform.git && cd griote-Platform
git remote add upstream git@github.com:griote-project/griote-Platform.git
git config core.hooksPath .githooks          # checks your commit messages locally

# for each piece of work
git fetch upstream
git switch -c fix/short-description --no-track upstream/develop
# ... work, commit often ...
git push -u origin fix/short-description     # then open a pull request against `develop`
```

- Run the project with the steps of "Run it locally" in the [README](README.md). The demonstration
  mode of the frontend (`VITE_MOCK_API=1`) needs no backend at all.
- Branch names start with `feature/`, `fix/`, `docs/` or `chore/`, then a short English description.
- Commits follow `type(scope): description` (see below) and are small: one change that stands alone
  per commit. A pull request is rebase-merged, so every commit of yours lands as it is.
- Code, identifiers and comments are in English. French is only for what users read: screens,
  page content, API error messages, emails.
- Run the checks of the area you touched before you push (see "Checks before a PR" at the end).
  CI runs the same ones; for a first contribution a maintainer has to approve the run.
- Keep a pull request to one subject, link its issue (`Closes #123`) and fill in the template.
- Never commit a secret, a `.env` file, or a real person's data. Found a vulnerability? Do not open
  an issue: follow [SECURITY.md](SECURITY.md).

**What a review looks at:** it does what the issue asks and nothing more; it has a test when it
changes behaviour; it follows the conventions around it (the backend architecture is described in
`.claude/skills/design-patterns/SKILL.md`, the frontend and infrastructure rules in
`.claude/rules/`); and its commits tell the story. Expect a first answer within a few days.

The rest of this file is the maintainers' workflow (branches, releases, deployments). As a
contributor you only need the parts about commit messages and pull requests.

## First setup (once per clone)

```bash
git config core.hooksPath .githooks
```

This enables the `commit-msg` hook that checks every message before the commit is created.
CI runs the same check (`scripts/git/check-commit-msg.sh`) on every pull request, so a
skipped hook is still caught.

## Branches

| Branch | Permanent | Role | Deleted |
| --- | --- | --- | --- |
| `main` | yes | Production: every merge into it is deployed | never |
| `develop` | yes | Integration of finished work | never |
| `feature/*`, `fix/*`, `docs/*`, `chore/*` | no | One piece of work, cut from `develop`, merged into `develop` | automatically, once merged |
| `hotfix/*` | no | Production emergency, cut from `main`, merged into `main` | automatically, once merged |

There are no release branches: what runs in production becomes a version when the maintainer
tags it (see Deployments and versions).

The model is enforced, not just written down:

- The `Branch name` check refuses a pull request whose branch breaks it: an unknown prefix, a
  `release/*` branch, a hotfix aimed at `develop`, or anything other than `develop` and
  `hotfix/*` aimed at `main` (`scripts/git/check-branch.sh`).
- GitHub deletes a branch as soon as its pull request is merged.
- A hotfix comes back to `develop` by hand: after a commit reaches `main` without going through
  `develop`, open a pull request `main` → `develop` (merge commit, see Pull requests below).
  Shipping `develop` adds only an empty merge commit to `main`, which needs no pull request back.
- A `develop` → `main` pull request may keep the title GitHub proposes ("Develop"): it is a merge
  commit, so only the forbidden mentions are checked there.
- `scripts/git/prune-branches.sh` deletes your local copies of merged branches
  (`--dry-run` to see them first).

- Cut work branches from the remote without tracking it, so a plain `git push` can never
  land on `develop`:
  ```bash
  git fetch origin
  git switch -c feature/depot-comments --no-track origin/develop
  git push -u origin feature/depot-comments
  ```
- Names are short, English, kebab-case.
- `main` and `develop` are protected: no direct push, no force push, no deletion, and a
  pull request can only merge once CI is green.

## Commit messages

```
type(scope): description
```

- **type**: `feat` (user-facing addition), `fix` (bug fix), `perf`, `refactor` (no behaviour
  change), `docs`, `test`, `build` (dependencies, Dockerfiles), `ci` (workflows), `chore`
  (tooling, housekeeping), `style` (formatting only), `revert`.
- **scope** (optional, lowercase): the domain or area touched. Backend domains: `account`, `member`,
  `taxonomy`, `depot`, `content`, `analytics`, `storage`, `mail`. Cross-cutting: `ui`, `admin`,
  `auth`, `ci`, `docker`, `deps`, `tooling`.
- **description**: English, imperative or a plain statement of the result, 100 characters
  max for the whole header.
- **breaking change**: add `!` after the type or scope (`feat(api)!: drop the v1 routes`) and
  explain it in the body.
- **body** (optional): the why and any consequence (a migration to apply, a variable to set).
  Not a file list: the diff already is one.

Commits are **atomic and many**: one commit per smallest change that stands on its own and
leaves the build green, made as you go. A migration, a store method, a service rule, a DTO, a
route, a test, an email template, a component, a label or a doc section is each its own commit
when it can be. Refactoring, behaviour and formatting never share a commit, nor do backend,
frontend and docs. Since pull requests are rebase-merged, this granularity is the history of
`develop` and `main`.

### Never in a commit or a pull request

No mention of Claude, Anthropic, AI or any generation tool: no `Co-Authored-By` trailer for
a tool, no "Generated with …" line, nothing in the body or the PR description. The author of
the work is the person who opens the PR. The hook and CI reject these mentions; the only
accepted occurrences are the file name `CLAUDE.md` and the `.claude/` directory.

Also never: secrets or `.env`, `git push --force`, rewriting history that is already pushed,
editing a Flyway migration that is already applied.

## Pull requests

- Into `develop`: **rebase merge**. Every commit of the branch lands on `develop` as it is, so
  each one must follow the commit format above and leave the build green on its own. CI checks
  the title, the description and every commit of the PR.
- From `develop` or `hotfix/*` into `main`, and from `main` back into `develop`: **merge
  commit**, never squash or rebase. Either would create commits one branch has and the other
  does not, and `main` and `develop` would drift apart at every deployment.
- Fill in the PR template: what, why, the checks you ran, and anything to do on deploy.

### Who merges

- Into `develop`: anyone, including a coding agent, through `scripts/git/merge-to-develop.sh <pr>`.
  It refuses any other base branch, a draft, a title outside the commit format, a forbidden
  mention, or checks that are not green; then it rebase-merges and deletes the branch, or,
  for `main` coming back after a hotfix, merges with a merge commit.
- Into `main`: **only the maintainer**, by hand. A coding agent never merges into `main`: the
  shared agent settings deny `gh pr merge` and direct pushes to `main` and `develop`, so the
  script above is its only way to merge.

## Deployments and versions

Deploying and versioning are two separate things.

**Every merge into `main` is deployed.** The `Deploy` workflow builds the images of that commit
(`backend-griote:sha-<commit>` and `frontend-griote:sha-<commit>`) and runs them in
production, about five minutes after the merge. It creates no tag and no version.

**A version is the maintainer's decision.** When what runs in production deserves a version,
the maintainer runs Actions → **Tag a version** → **Run workflow** with the number. It tags the
commit of the last successful deployment (or another commit given in the form) as `vX.Y.Z`,
publishes the GitHub release with notes generated from the pull requests merged since the
previous version, and adds the version to that commit's images. Nothing else ever creates a
tag.

Versions follow [SemVer](https://semver.org), and the number is picked by hand:

| Since the last version | Next version |
| --- | --- |
| only fixes | patch: `1.4.2` → `1.4.3` |
| at least one new feature | minor: `1.4.2` → `1.5.0` |
| a breaking change | major: `1.4.2` → `2.0.0` |

The workflow refuses a number that exists already or is not higher than the last version.

### Redeploy or roll back

Actions → **Deploy** → **Run workflow**, with the commit, branch or tag to run (`v1.4.0`, or a
commit hash). Its images are reused from Docker Hub when they exist, built otherwise, and its
own `docker-compose.prod.yml` goes with them, so an earlier commit rolls the whole stack back.
Database migrations do not roll back: a change with a Flyway migration can only be undone by
a new change.

## Dependencies and credentials

- Dependabot opens update PRs against `develop` every Monday: GitHub Actions, Maven, pnpm
  and the Docker base images (majors of Node and Java excluded). They go through CI and
  are merged like any other PR.
- The `Credentials check` workflow tests the Docker Hub token and SSH access to the VPS every
  Monday. A red run means a secret to renew before it is needed.

## Checks before a PR

CI runs the same checks on every pull request (`Backend tests`, `Frontend checks`, and a build
of both Docker images), plus `Commit messages`. Run them locally first:

```bash
cd frontend && pnpm typecheck && pnpm lint && pnpm build
cd backend  && ./mvnw test        # ./mvnw verify when persistence changed (needs Docker)
```
