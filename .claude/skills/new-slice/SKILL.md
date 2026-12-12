---
name: new-slice
description: Build one feature end to end (migration → entity → service → endpoint → screen → tests) following this repository's conventions. Use when implementing a slice from PLAN.md, adding a new entity or resource, or extending an existing one with a new field, rule or screen.
---

# new-slice

One slice is one feature, vertical: database to screen, tested, in a single
commit. Use the `Item` feature as the reference implementation at every step —
copy its structure instead of inventing a new one.

Do the steps in order. Do not start a step before the previous one compiles.

## 1. Migration

Add a new file in `backend/src/main/resources/db/migration/` named
`V<next>__<snake_case_description>.sql`. Never edit a migration that already
exists. Pick the next free number. Add indexes for the columns the queries
filter on. Use `timestamptz` for timestamps and `numeric` for money.

## 2. Entity and repository

- Entity in `backend/src/main/java/com/example/app/<feature>/`, mirroring
  `item/Item.java`: `@Entity`, `@Table`, identity id, `@PrePersist` /
  `@PreUpdate` for `createdAt` / `updatedAt`, enums as `@Enumerated(STRING)`.
- Repository extends `JpaRepository<T, Long>`, with derived query methods that
  take a `Pageable` for every list.

## 3. Service signatures only

Create the `@Service`, annotated `@Transactional(readOnly = true)` with
`@Transactional` on the writing methods, constructor-injecting the repository.
Write every method signature the plan needs, with an empty body or
`throw new UnsupportedOperationException()`. Goal: the tests compile.

## 4. Service tests (must fail)

Write `<Feature>ServiceTest` extending `support.AbstractIntegrationTest`, taking
the rules from `PLAN.md` — one test per rule, boundaries included (zero, empty,
exact limit). Names describe behaviour, e.g. `shouldRejectItemWithBlankName`.
Run `make test-back` and confirm they fail for the right reason.

## 5. Implement the service

Fill the methods until the tests are green. Business rules live here and nowhere
else. Missing resources throw `NotFoundException.of("<Entity>", id)`.

## 6. DTOs, controller and endpoint tests

- DTOs as `record`s in `<feature>/dto/`: a request record per operation with
  Bean Validation annotations, and a response record with a static
  `from(entity)`. The entity never leaves the controller.
- `@RestController` on `/api/<plural>`, delegating to the service, returning
  `PageResponse.of(...)` for lists (with `@PageableDefault`), `201` + `Location`
  on create and `204` on delete. One `@Operation(summary = ...)` per endpoint so
  Swagger stays readable. Errors are already turned into `ProblemDetail` by
  `common/GlobalExceptionHandler`.
- `<Feature>ControllerTest` with `@AutoConfigureMockMvc`: happy path, validation
  error (400) and not found (404) for each endpoint.

## 7. Frontend api module

Add the DTO types to `frontend/src/api/types.ts` and one function per endpoint
in `frontend/src/api/<feature>.ts`, following `api/items.ts` (pass `signal`,
return `request<T>`). Re-export it from `api/index.ts`. No component ever calls
`fetch` directly.

## 8. Screen and component test

Add the view in `frontend/src/views/` and its route in `router/index.ts`. Handle
the three states with the shared components: `LoadingState`, `ErrorState`,
`EmptyState`. Reuse `StatusBadge` and the Tailwind classes already used by
`ItemListView.vue` so the look stays consistent. Write
`<View>.spec.ts` covering loaded data, the empty list and a failed request, with
the api module mocked via `vi.mock`.

## 9. Close the slice

Run `make check` and fix whatever fails. Then tick the slice's checkbox in
`PLAN.md`, add a one-line note about any decision or deviation, and commit
everything in one descriptive commit.
