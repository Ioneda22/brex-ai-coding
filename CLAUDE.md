# CLAUDE.md

Full-stack skeleton: Postgres + Spring Boot REST API + Vue web app. `Item` is a
generic example entity — adapt or delete it, it carries no domain meaning.

## Stack and layout

- `backend/` — Java 21, Spring Boot 3, Maven, Flyway, springdoc. Every endpoint
  lives under `/api`. Packages: `common/` (errors, `PageResponse`) and one
  package per feature (`item/`, with `dto/` inside it).
- `frontend/` — Vue 3, Vite, TypeScript, Vue Router, Tailwind. `src/api/`
  (HTTP + DTO types), `src/views/`, `src/components/`, `src/router/`.
- `docker-compose.yml` — Postgres on host port 55432 (db/user/pass: `app`).
- Tests: JUnit 5 + MockMvc + Testcontainers (extend
  `support/AbstractIntegrationTest`); Vitest + Vue Test Utils (`*.spec.ts`).

## Commands

| Command | When |
| --- | --- |
| `make setup` | once after cloning, installs both dependency sets |
| `make dev` | database + API + web app together (API :8080, web :5173) |
| `make db-reset` | start over from a clean database and re-run the seed |
| `make test-back` / `make test-front` | one suite while iterating |
| `make check` | tests + both builds; must pass before anything is "done" |

Docker must be running: `make dev` and `make test-back` both need it. One test:
`mvn test -Dtest=ItemServiceTest#shouldX` in `backend/`, or
`npm run test -- ItemListView` in `frontend/`. Swagger UI:
http://localhost:8080/swagger-ui.html — `README.md` has the other URLs.

## Workflow

- The problem statement is `docs/PROBLEM.md` and the plan is `PLAN.md` at the
  root. When they exist, read both before doing any work and follow the plan's
  slices in order.
- Implement in **vertical slices** — migration, entity, service, endpoint,
  screen and tests of one feature before starting the next. Follow the
  `new-slice` skill.
- For business rules, first create the minimum structure that makes the tests
  compile (migration, entity, repository, and the service with empty methods or
  ones throwing `UnsupportedOperationException`), then write the service tests
  from `PLAN.md`, run them to confirm they fail, and only then implement.
- Run `make check` before saying anything is ready, and fix whatever fails
  without asking.
- One commit per slice, with a descriptive message.
- When a slice is finished, tick its checkbox in `PLAN.md` and note any decision
  or deviation from the plan in a single line. `PLAN.md` is the project's
  progress record — do not create changelogs or other tracking files.

## Definition of done

`make check` green, tests covering what was created, loading/error/empty states
handled on every screen.

## Golden rules

**Tests**

- Every new endpoint has a happy-path test, a validation-error test and a
  not-found test.
- Service tests cover the business rules, boundaries included (zero, empty,
  exact limit).
- Test names describe behaviour, e.g. `shouldRejectItemWithBlankName`.
- Tests come from the rules in `PLAN.md`, never from the implementation.
- Red tests during implementation are expected — keep going until they are
  green. If you conclude a test's expectation is wrong (expected value, assert
  or scenario), do not change, delete or disable it. Stop and explain why.

**Code**

- Business rules live in the service, never in the controller or the frontend.
- Money is always `BigDecimal` or cents, never `double`.
- Small methods; no abstraction before there are two real usages.
- Never edit an existing migration — always add a new one.
- No commented-out code, no stray TODOs, no new dependency without a reason.
- Do not touch files outside the current slice's scope.

**Frontend**

- Every screen handles loading, error and empty list.
- Every HTTP call goes through the `api/` module.
