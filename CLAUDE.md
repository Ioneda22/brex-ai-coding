# CLAUDE.md

Full-stack skeleton: Postgres + Spring Boot REST API + Vue web app. `Item` is a
generic example entity — adapt or delete it, it carries no domain meaning.

## Stack and layout

- `backend/` — Java 21, Spring Boot 3, Maven, Flyway, springdoc. Endpoints all
  under `/api`. Packages: `common/` (errors, `PageResponse`) plus one per
  feature (`item/`, with `dto/` inside it).
- `frontend/` — Vue 3, Vite, TypeScript, Vue Router, Tailwind: `src/api/`
  (HTTP + DTO types), `src/views/`, `src/components/`, `src/router/`.
- `docker-compose.yml` — Postgres on host port 55432 (db/user/pass: `app`).
- Tests: JUnit 5 + MockMvc + Testcontainers (extend
  `support/AbstractIntegrationTest`), Vitest + Vue Test Utils (`*.spec.ts`).

## Commands

| Command | When |
| --- | --- |
| `make setup` | once after cloning, installs both dependency sets |
| `make dev` | database + API + web app together (API :8080, web :5173) |
| `make db-reset` | start over from a clean database and re-run the seed |
| `make test-back` / `make test-front` | one suite while iterating |
| `make check` | tests + both builds; must pass before anything is "done" |

Docker must be running for `make dev` and `make test-back`; the whole backend
suite failing at once is Docker, not the code — read
`backend/target/surefire-reports/<class>.txt` and the README's troubleshooting.
These commands are excluded from the sandbox in `.claude/settings.json`, because
Testcontainers cannot reach the Docker socket from inside it.
One test: `mvn test -Dtest=ItemServiceTest#shouldX` in `backend/`,
`npm run test -- ItemListView` in `frontend/`. Swagger UI:
http://localhost:8080/swagger-ui.html — `README.md` has the other URLs.

## Workflow

- The problem is `docs/PROBLEM.md`, the plan `PLAN.md` at the root. Read both
  before any work and follow the slices in order. No `PLAN.md` yet? Copy
  `docs/PLAN_TEMPLATE.md` and fill it in first — the tests come from it.
- Implement in **vertical slices** — migration, entity, service, endpoint,
  screen and tests of one feature before the next. Follow the `new-slice` skill.
- For business rules, first create the minimum structure that makes the tests
  compile (migration, entity, repository, service methods throwing
  `UnsupportedOperationException`), then write the service tests from `PLAN.md`,
  run them to confirm they fail, and only then implement.
- Run `make check` before saying anything is ready; fix what fails, don't ask.
- Before committing, hand the diff to the `reviewer` subagent; fix its blockers.
- One commit per slice, with a descriptive message.
- Finishing a slice: tick its checkbox in `PLAN.md`, note any decision or
  deviation in one line. That file is the progress record — no changelogs.

## Definition of done

`make check` green, tests covering what was created, loading/error/empty states
on every screen.

## Golden rules

**Tests**

- Every new endpoint has a happy-path test, a validation-error test and a
  not-found test.
- Service tests cover the business rules, boundaries included (zero, empty,
  exact limit). They come from `PLAN.md`, never from the implementation.
- Test names describe behaviour, e.g. `shouldRejectItemWithBlankName`.
- Red tests during implementation are expected — keep going until they are
  green. If you conclude a test's expectation is wrong (expected value, assert
  or scenario), do not change, delete or disable it. Stop and explain why.
- A new field breaks existing tests mechanically: update their fixtures and call
  sites to keep the same scenario. Weakening the assertion instead is not ok.

**Code**

- Business rules live in the service, never the controller or the frontend.
- Money is always `BigDecimal` or cents, never `double`.
- Small methods; no abstraction before there are two real usages.
- Never edit an existing migration — always add a new one.
- No commented-out code, stray TODO or dependency added without a reason.
- Do not touch files outside the current slice's scope, except what the slice
  makes stop compiling or passing.

**Frontend**

- Every screen handles loading, error and empty list.
- Every HTTP call goes through the `api/` module.
