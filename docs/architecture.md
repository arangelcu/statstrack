# Architecture

StatsTrack is a modular monolith: one Spring Boot application and one React single-page app.

```
React SPA (Vite) ──HTTPS/JSON + JWT──▶ Spring Boot API ──JPA/Flyway──▶ PostgreSQL (H2 in dev)
```

## Backend packages

| Package | Responsibility |
| --- | --- |
| `security` | Login, JWT, roles, per-entity access scopes, users and tenants |
| `tenant` | `TenantContext` + filter; Hibernate `@TenantId` isolates rows by `tenant_id` |
| `nomenclator`, `organization` | Lists/trees and the entity tree (materialized `path`, so a subtree is one `LIKE` query) |
| `model` | Versioned models (rows, columns, formulas), assignments, periods and the period generator |
| `stats` | Submissions, cell values, the review workflow, consolidation, monthly roll-up, Excel export |
| `imports`, `audit` | Excel readers and the change history |

## Key ideas

- **Multi-tenancy:** a single schema, every table carries `tenant_id`, set from the JWT by `TenantFilter`; Hibernate adds it to every query. Details in [ADR 0002](adr/0002-multi-tenancy.md).
- **Versioned models:** editing a published model creates a draft version; periods and submissions keep pointing at the version they were filled with.
- **Consolidation:** a parent's value is computed on read from its descendants' `SUBMITTED`/`APPROVED` submissions using each row's aggregation rule. Computed columns are then re-evaluated over the summed values, so `% compliance` is a ratio of sums, never a sum of ratios.
- **Formulas:** a small restricted expression language (`[COLUMN]`, arithmetic, no code execution), see [ADR 0003](adr/0003-restricted-formulas.md). Accumulated columns (year-to-date, all-time, previous year) are resolved before formulas run.
- **Access:** role for what you may configure, `user_scope` rows for where you may fill, review or read (optionally including descendants).
- **Errors:** the API answers with `message` set to a stable key such as `model.notPublished`; the UI translates it.

## Frontend

React 19 + TypeScript, TanStack Query for server state and TanStack Table for grids, react-i18next (es/en). Components are written in-house on Radix primitives and Tailwind v4 tokens ([ADR 0004](adr/0004-own-ui-components.md)); colors, dark mode and the six accent themes are CSS variables in `src/index.css`. Forms open as inline panels instead of modals.
