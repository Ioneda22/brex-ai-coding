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
- Tests: JUnit 5 + Mockito for services (no Spring, no database), MockMvc +
  Testcontainers for controllers (extend `support/AbstractIntegrationTest`);
  Vitest + Vue Test Utils on happy-dom (`*.spec.ts`).

## Commands

| Command | When |
| --- | --- |
| `make setup` | once after cloning, installs both dependency sets |
| `make warm` | once before starting work; pays the Docker and Spring start-up costs up front |
| `make quick` | **the inner loop** — unit tests only, no Docker, ~10s |
| `make dev` | database + API + web app together (API :8080, web :5173) |
| `make db-reset` | start over from a clean database and re-run the seed |
| `make test-back` / `make test-front` | one full suite when you need the real stack |
| `make check` | tests + both builds; the gate before the final commit |

`make quick` needs no Docker. Docker must be running for `make dev`,
`make warm`, `make test-back` and `make check`; the whole backend
suite failing at once is Docker, not the code — read
`backend/target/surefire-reports/<class>.txt` and the README's troubleshooting.
These commands are excluded from the sandbox in `.claude/settings.json`, because
Testcontainers cannot reach the Docker socket from inside it. The exclusion
matches the start of the command, so run them bare from the repository root:
`make check`, never `cd x && make check` or `time make check`.
One test: `mvn test -Dtest=ItemServiceTest#shouldX` in `backend/`,
`npm run test -- ItemListView` in `frontend/`. Swagger UI:
http://localhost:8080/swagger-ui.html — `README.md` has the other URLs.

## Workflow

- The problem is `docs/PROBLEM.md`, the plan `PLAN.md` at the root. Read both
  before any work and follow the slices in order. No `PLAN.md` yet? Copy
  `docs/PLAN_TEMPLATE.md` and fill it in first — the tests come from it.
- Implement in **vertical slices** — migration, entity, service, endpoint,
  screen and tests of one feature before the next. Follow the `new-slice` skill.
- `Item` is the reference implementation, and these three files carry every
  convention the rest repeats: `item/ItemService.java`,
  `item/ItemServiceTest.java`, `views/ItemListView.vue`. Read those before a new
  feature rather than browsing the whole package, and reach for the others only
  when the slice actually needs that shape.
- For business rules, first create the minimum structure that makes the tests
  compile (migration, entity, repository, service methods throwing
  `UnsupportedOperationException`), then write the service tests from `PLAN.md`,
  run them to confirm they fail, and only then implement.
- Run `make quick` after every change; fix what fails, don't ask. It needs no
  Docker and takes about ten seconds, so there is never a reason to batch it up.
- `make dev` runs for the whole session, started before the first slice. Each
  green `make quick` touches a trigger file, DevTools restarts the API on it, and
  Flyway applies each new migration on that restart, so a slice is live the
  moment `make quick` passes — there is never a wait to see it work. Code that
  only compiles, with red tests, does not reach the running app.
  Do not close a slice without opening its screen.
- `make check` is the gate before the *final* commit of the session, not a
  per-slice ritual: it starts Testcontainers and runs both production builds.
- One commit per slice, with a descriptive message.
- Hand the diff to the `reviewer` subagent once, before the final commit, over
  everything the session built; fix its blockers.
- Finishing a slice: tick its checkbox in `PLAN.md`, note any decision or
  deviation in one line. That file is the progress record — no changelogs.

## Definition of done

Per slice: `make quick` green, tests covering what was created,
loading/error/empty states on every screen, **and the screen seen working in
the running app**. A green suite is not a working feature — a slice is done
when you have opened it in the browser and watched it do its job.

Before the final commit: `make check` green and the `reviewer` pass done.

## Golden rules

**Tests**

- Service tests are plain Mockito unit tests with a mocked repository — no
  Spring context and no database, so they stay in the inner loop. Controller
  tests extend `support/AbstractIntegrationTest` and hit a real Postgres.
  Whatever is persistence rather than a rule — generated ids, timestamps, real
  paging and filtering — is proven in the controller test, not the service test.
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
