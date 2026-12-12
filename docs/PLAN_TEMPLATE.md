# Plan

Copy this file to `PLAN.md` at the repository root and fill it in before writing
code. Keep it short — it is the contract the agent and the tests work from, and
the project's progress record.

## Problem and user

Who uses this, and what they cannot do today. Two or three lines.

## In the MVP

- ...

## Out of scope

- ...

## Business rules

Numbered, testable, one rule per line. Include the boundaries (zero, empty,
exact limit) — the service tests come straight from this list.

1. ...
2. ...

## Data model

One block per entity: fields with types, required or optional, and the
relationships. Note the enums and their values.

```
Entity
  field  type  constraints
```

## Endpoints

| Method | Path | Purpose | Request | Response |
| --- | --- | --- | --- | --- |
| GET | `/api/...` | | | |

## Screens and user journey

One line per screen: what it shows, what the user can do there, and where they
go next.

## Slices, in implementation order

Each slice is one vertical feature: migration → entity → service → endpoint →
screen → tests. Keep them small enough to commit one at a time.

- [ ] Slice 1: ...
  - notes:
- [ ] Slice 2: ...
  - notes:
- [ ] Slice 3: ...
  - notes:

## What production would still need

Auth, multi-tenancy, observability, rate limiting, pagination limits, migrations
review, CI — list only what is actually relevant here.
