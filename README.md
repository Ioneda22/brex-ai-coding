# brex-ai-coding

Full-stack skeleton: PostgreSQL + Spring Boot REST API + Vue 3 web app, with the
Claude Code harness (`CLAUDE.md`, a `new-slice` skill, a `reviewer` subagent and
a plan template) already set up.

`Item` is a generic example entity used to pin down the conventions. It carries
no domain meaning — adapt or delete it.

## Requirements

- Java 21 and Maven
- Node 20+
- Docker (the database and the backend tests both need the engine running)

## Before a timed session

Cold starts are the thing most likely to cost you minutes at the worst moment.
Fifteen minutes ahead, run through this:

```bash
docker info          # Docker engine answering? Rancher Desktop can take minutes to boot
make warm            # pulls the Postgres image, primes Maven and the Spring context
make check           # one green run, so nothing is cold and nothing is broken
make dev             # smoke-test the UI at http://localhost:5173, then Ctrl-C
git tag -f interview-start   # the reviewer diffs the whole session from this tag
```

Testcontainers is configured to reuse its Postgres container between runs
(`.withReuse(true)` plus `testcontainers.reuse.enable=true` in
`~/.testcontainers.properties`), so once `make warm` has run, later suites skip
the container start entirely.

## Running from scratch

```bash
make setup   # install backend and frontend dependencies, once after cloning
make dev     # start Postgres, the API and the web app together
```

`Ctrl-C` stops the API and the web app; the database keeps running
(`make db-down` stops it).

## URLs

| What | URL |
| --- | --- |
| Web app | http://localhost:5173 |
| API | http://localhost:8080/api/items |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Postgres | `localhost:55432` — database, user and password all `app` |

Vite proxies `/api` to the backend, so the web app calls the API with no CORS
setup.

## Commands

| Command | What it does |
| --- | --- |
| `make setup` | install backend and frontend dependencies |
| `make dev` | database + API + web app together |
| `make run-back` / `make run-front` | one side only |
| `make db-up` / `make db-down` | start / stop Postgres |
| `make db-reset` | destroy the database and start a fresh, re-seeded one |
| `make quick` | **inner loop** — unit tests only, no Docker (~10s) |
| `make warm` | prime Docker, the Postgres image and the Spring context |
| `make test-back` / `make test-front` | one full test suite |
| `make test` | both suites |
| `make build` | backend jar + frontend bundle |
| `make check` | every test and both builds — the gate before the final commit |
| `make clean` | remove build output |

### Which loop to run

`make quick` runs the Mockito service tests and the Vue tests. It starts no
Docker, loads no Spring context and packages nothing, so it is the command to
run after every change. `make check` additionally starts a Postgres container
for the controller tests and produces both production builds; run it before the
final commit, not after every edit.

Measured on this machine, warm: `make quick` ~10s, `make check` ~30s.

`make help` lists them too.

## Layout

```
backend/            Spring Boot API (Java 21, Maven, Flyway, springdoc)
frontend/           Vue 3 + Vite + TypeScript + Tailwind
docker-compose.yml  PostgreSQL 16
Makefile            every entry point above
CLAUDE.md           conventions and workflow for the agent
.mcp.json           Playwright browser tools, so the agent can open each screen
docs/
  PLAN_TEMPLATE.md  copy to PLAN.md and fill in before coding
.claude/
  settings.json     pre-approved commands, sandbox exclusions for Docker
  agents/           reviewer subagent
  skills/new-slice/ step-by-step for a vertical slice
```

## Troubleshooting

**Every backend test fails at once**, and `make quick` is green — the split is
telling you it is Docker, not your code: only the controller tests need a
container. The message is usually
`NoClassDefFoundError: Could not initialize class ...` — Testcontainers could not
reach Docker, so no test ever ran. The real cause is in
`backend/target/surefire-reports/<class>.txt`. "Could not find a valid Docker
environment" while `docker info` works means something is blocking the Docker
socket for the JVM (on Windows, the `npipe` the Docker context points at). An
agent sandbox is the usual culprit: `.claude/settings.json` already lists the
Docker-dependent commands under `sandbox.excludedCommands` so they run outside
it, and the same key works in `~/.claude/settings.json` for other tools.

**Port already in use** — 8080 (API), 5173 (web) or 55432 (Postgres) is taken by
another process; stop it, or change the port in `docker-compose.yml` /
`application.yml` and add a matching Vite proxy target.

## Working on it

Write the problem statement in `docs/PROBLEM.md`, copy `docs/PLAN_TEMPLATE.md`
to `PLAN.md` and fill it in, then build the slices in order. `CLAUDE.md` holds
the rest of the rules.
