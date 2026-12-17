---
name: new-slice
description: Build one feature end to end (migration → entity → service → endpoint → screen → tests) following this repository's conventions. Use when implementing a slice from PLAN.md, adding a new entity or resource, or extending an existing one with a new field, rule or screen.
---

# new-slice

One slice is one feature, vertical: database to screen, tested, in a single
commit. Use the `Item` feature as the reference implementation at every step —
copy its structure instead of inventing a new one.

Do the steps in order; do not start one before the previous compiles.

**Extending an existing feature** (a new field, filter or rule on `Item` or on
anything already built) runs the same steps, with one difference: changing a
record DTO, an entity constructor or a service signature breaks every caller at
once. Fix the callers — controller, existing tests, fixtures — in the same step
that changes the signature, then run the tests. Keep each existing test's
scenario intact; add the new argument, never relax the assertion.

## 1. Migration

Add a new file in `backend/src/main/resources/db/migration/` named
`V<next>__<snake_case_description>.sql`. Never edit a migration that already
exists. Pick the next free number. Add indexes for the columns the queries
filter on. Use `timestamptz` for timestamps and `numeric` for money. A new
`NOT NULL` column on a populated table needs a `DEFAULT`, and an enum column a
`CHECK` constraint listing its values — keep the two in step with the Java enum.

Then a second migration, `V<next+1>__seed_<plural>.sql`, inserting three to
five realistic rows (see `V2__seed_items.sql`). The screen is demoed the moment
it exists, and a screen that opens on its empty state demos nothing. Cover each
enum value at least once so filters have something to show.

## 2. Entity and repository

- Entity in `backend/src/main/java/com/example/app/<feature>/`, mirroring
  `item/Item.java`: `@Entity`, `@Table`, identity id, `@CreationTimestamp` /
  `@UpdateTimestamp` on `createdAt` / `updatedAt`, enums as
  `@Enumerated(EnumType.STRING)`. Add the field to the constructor, not only a
  setter, so nothing can be persisted half-built.
- Repository extends `JpaRepository<T, Long>`, every list taking a `Pageable`.
  One optional filter: a derived method (`findByStatus`). Two or more: a single
  `@Query` with `(:param IS NULL OR e.field = :param)` per filter, so the
  combinations do not multiply into one method each.

## 3. Service signatures only

Create the `@Service`, annotated `@Transactional(readOnly = true)` with
`@Transactional` on the writing methods, constructor-injecting the repository.
Write every method signature the plan needs, with an empty body or
`throw new UnsupportedOperationException()`. Goal: the tests compile.

## 4. Service tests (must fail)

Write `<Feature>ServiceTest` as a plain Mockito unit test — `@ExtendWith(
MockitoExtension.class)`, `@Mock` the repository, `@InjectMocks` the service,
copying `ItemServiceTest`. No Spring context and no database: this is the inner
loop and it has to stay fast. Take the rules from `PLAN.md` — one test per rule,
boundaries included (zero, empty, exact limit). Names describe behaviour, e.g.
`shouldRejectItemWithBlankName`. Where a rule is really persistence (a generated
id, a timestamp, paging or filtering actually hitting the database), leave it to
the controller test in step 6 instead of faking it here.

Run `make quick` and confirm they fail for the right reason.

## 5. Implement the service

Fill the methods until `make quick` is green. Business rules live here and
nowhere else. Missing resources throw `NotFoundException.of("<Entity>", id)`.

## 6. DTOs, controller and endpoint tests

- DTOs as `record`s in `<feature>/dto/`: a request record per operation with
  Bean Validation annotations, and a response record with a static
  `from(entity)`. The entity never leaves the controller.
- `@RestController` on `/api/<plural>`, delegating to the service, returning
  `PageResponse.of(...)` for lists (with `@PageableDefault`), `201` + `Location`
  on create and `204` on delete. One `@Operation(summary = ...)` per endpoint so
  Swagger stays readable. Errors are already turned into `ProblemDetail` by
  `common/GlobalExceptionHandler`.
- `<Feature>ControllerTest` extending `support.AbstractIntegrationTest` with
  `@AutoConfigureMockMvc`: happy path, validation error (400) and not found
  (404) for each endpoint, plus the paging and filtering boundaries that the
  service test left alone. This is the one suite that needs Docker, so run it
  with `make test-back` rather than on every save.

## 7. Frontend api module

Add the DTO types to `frontend/src/api/types.ts`, mirroring the Java records
field for field — an enum becomes an `['A', 'B'] as const` array plus its
`(typeof X)[number]` type, so a screen can loop over the options. Then one
function per endpoint in `frontend/src/api/<feature>.ts`, following
`api/items.ts` (pass `signal`, return `request<T>`), re-exported from
`api/index.ts`. No component ever calls `fetch` directly.

## 8. Screen and component test

Add the view in `frontend/src/views/` and its route in `router/index.ts`. Handle
the three states with the shared components: `LoadingState`, `ErrorState`,
`EmptyState`. Reuse the Tailwind classes already used by `ItemListView.vue` so
the look stays consistent; `StatusBadge` is typed to one enum, so a second enum
gets its own small badge component rather than a widened `StatusBadge`. With
more than one filter on a list, make them combine, reset the page when any of
them changes, and word the empty state for the filters as a set. Write
`<View>.spec.ts` covering loaded data, the empty list and a failed request, with
the api module mocked via `vi.mock`.

## 9. See it working

`make dev` is already running, so the API has restarted with the new migration
and Vite has reloaded the screen. Check it in this order, cheapest first:

1. **API.** `curl -s http://localhost:8080/api/<plural>` (exactly that form — it
   is pre-approved). Confirm the seed rows come back and the JSON field names
   match `types.ts`. Connection refused means the restart failed: that is this
   slice's bug, fix it now.
2. **Screen.** With the `playwright` browser tools: `browser_navigate` to
   `http://localhost:5173/<route>`, one `browser_snapshot` to get element refs,
   then run the slice's **Demo** line from `PLAN.md` — create one, see it in
   the list, submit it invalid and see the error. Take a snapshot only when you
   need refs or want to confirm a result; never ask for screenshots. A demo
   path should cost two or three snapshots, not one per click.
3. **Hand over.** End the step by giving the user the URL and the demo path in
   three short steps, so they can show it. If the browser tools are not
   available, do step 1, then stop and hand over — never write "verified" for a
   screen you did not open.

This step exists because a green suite and a working feature are different
claims. Tests prove the rules; only the running app proves the wiring — the
route reaching the view, the migration reaching the dev database, the JSON field
names matching the TypeScript. Each of those has passed its tests while being
wrong.

If the app will not start, that is this slice's bug and it is found now, not at
the end of the session when three slices are stacked on top of it.

## 10. Close the slice

Run `make quick`, then `make test-back` once for the new controller test, and
fix whatever fails. Tick the slice's checkbox in `PLAN.md`, add a one-line note
about any decision or deviation, and commit everything in one descriptive
commit.

Do not run `make check` or the `reviewer` subagent here — they belong to step 11
and cost minutes each.

## 11. Close the session (once, after the last slice)

Run `make check` and fix whatever fails. Hand the whole session's diff to the
`reviewer` subagent and fix the blockers it reports, in a final commit.
