# StatsTrack

[Leer en español](README.es.md) · [Architecture](docs/architecture.md)

Configurable statistical models, filled in by the leaves of an organization tree and **consolidated automatically** for every parent entity, with Excel export. Multi-tenant, bilingual (Spanish / English), MIT licensed.

> Rows are **indicators** (what is measured), columns are **categories** (how it is broken down: plan, real, men, women…). A model can have computed columns such as `[REAL] / [PLAN] * 100`.

## Screenshots

| Inbox | Consolidated summary with charts |
| --- | --- |
| ![Inbox](docs/screenshots/1-inbox.png) | ![Summary](docs/screenshots/2-summary-charts.png) |

| Dark theme | Entities |
| --- | --- |
| ![Dark theme](docs/screenshots/3-summary-dark.png) | ![Entities](docs/screenshots/4-entities.png) |

## What it does

| Module | Highlights |
| --- | --- |
| Security | Tenant-aware JWT login, roles (`SUPERADMIN`, `ADMIN`, `DESIGNER` who builds and publishes models without being an admin, `REPORTER`, `VIEWER`), **per-entity access scopes** (fills data / reviews and approves / read only, optionally with descendants), user administration page, own profile (name, language, password), tenant creation for superadmins |
| Nomenclators | Linear lists and trees (code, name, order, path), **bulk import from Excel** (code, name, parent code; children may come before parents) |
| Entities | Organization tree with types; branches can be moved (materialized paths are rewritten) |
| Configuration | Versioned models (draft → published), indicator/category designer, **generate the indicator rows from a nomenclator** keeping its hierarchy, formulas, aggregation per row (`SUM`, `AVG`, `MIN`, `MAX`), assignment to an entity or to it and all descendants, periods (opened by hand or generated for a date range) |
| Model types | Two independent axes: **shape** (grid of indicators × categories, or free **records** with typed fields) and **periodicity** (daily, weekly, monthly, quarterly, annual). Grids support plan vs. actual with `% compliance` formulas, **year-to-date / all-time accumulated columns** and **same period last year** comparatives. The parent of a record model sees the record count and the sum of every numeric field. |
| Statistical management | Inbox of pending models, editable grid, Draft → Submitted → Approved/Returned workflow, consolidated summary of any subtree, Excel export and **Excel import** into a draft grid (same layout as the export; computed columns are ignored) |
| Look and feel | Dark-gray shell (top bar, collapsible side menu, footer), uppercase icon-first buttons with a single accent-colored primary, floating-label fields with soft inline validation, paginated tables, notices with icons, light/dark theme switch plus six color themes (the active menu entry and primary buttons follow the chosen color), responsive layout with a side menu collapsed by default, per-screen help tours, and no modals: forms open as inline panels that replace the list. Theme tokens live in `frontend/src/index.css` |
| Demo accounts | `SEED_EXTRA_ADMIN` and `SEED_EXTRA_ADMIN_PASSWORD` create an extra administrator in the demo tenant at startup (also on an already seeded database), so credentials never live in the repo |
| Change history | Every successful write is recorded with who did it, and every cell change keeps its before/after value. Admins browse it on the History page |

## Run it

```bash
# backend (Java 17+, in-memory H2 + demo data by default)
cd backend && mvn spring-boot:run

# frontend
cd frontend && npm install && npm run dev      # http://localhost:5173
```

Demo login: organization `demo`, users `admin`, `corp` (reviewer of the root), `north`, `south` (reporters), password `admin123`. Fill the grid as `north` and `south`, submit, then open **Summary** as `corp` to see the sums and the recomputed percentage.

For PostgreSQL set `DB_URL`, `DB_USER`, `DB_PASSWORD`; also `JWT_SECRET`, `CORS_ORIGINS`, `SEED_ADMIN_PASSWORD` (admin/superadmin) and `SEED_DEMO_PASSWORD` (demo reporters), or `SEED_ENABLED=false`, in production. `docker build backend` produces the backend image.

## Stack

Spring Boot 4.2 (Java 17), Spring Security + OAuth2 resource server (HS256 JWT), Spring Data JPA, Hibernate `@TenantId`, Flyway, Apache POI · React 19, Vite, TypeScript, Tailwind v4, Radix, TanStack Query and Table, react-i18next.

Design decisions are in [`docs/adr`](docs/adr).

## Public demo

The demo runs on Render (static site + Docker web service + free Postgres, described by `render.yaml`). The frontend also deploys to Vercel as a static Vite site, see below.

### Vercel

`frontend/` deploys to Vercel as a static Vite site (`frontend/vercel.json`; set the project root directory to `frontend` and `VITE_API_URL` to the backend URL). Vercel does not run Java directly: host the backend image from `backend/Dockerfile` on Vercel's Container Runtime (beta) or any Docker host (Render, Fly.io) with a Postgres database, and set `CORS_ORIGINS` to the Vercel domain.

## Roadmap

More guided tours, event-driven notifications by e-mail, richer charts, more frontend tests.

## License

[MIT](LICENSE)

## End-to-end tests

`e2e/` has a Playwright test of the main flow (a reporter fills and submits, the parent sees the consolidation). With the API on :8080 and the frontend on :5173, run `npm install && npx playwright install chromium && npm test` inside `e2e/`. The same job runs in CI.
