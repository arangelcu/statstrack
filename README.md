# StatsTrack

Configurable statistical models, filled in by the leaves of an organization tree and **consolidated automatically** for every parent entity, with Excel export. Multi-tenant, bilingual (Spanish / English), MIT licensed.

> Rows are **indicators** (what is measured), columns are **categories** (how it is broken down: plan, real, men, women…). A model can have computed columns such as `[REAL] / [PLAN] * 100`.

## What it does

| Module | Highlights |
| --- | --- |
| Security | Tenant-aware JWT login, roles (`SUPERADMIN`, `ADMIN`, `REPORTER`, `VIEWER`), per-entity scope |
| Nomenclators | Linear lists and trees (code, name, order, path) |
| Entities | Organization tree with types; branches can be moved (materialized paths are rewritten) |
| Configuration | Versioned models (draft → published), indicator/category designer, formulas, aggregation per row (`SUM`, `AVG`, `MIN`, `MAX`), assignment to an entity or to it and all descendants, periods |
| Statistical management | Inbox of pending models, editable grid, Draft → Submitted → Approved/Returned workflow, consolidated summary of any subtree, Excel export |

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

## Public demo on Vercel

`frontend/` deploys to Vercel as a static Vite site (`frontend/vercel.json`; set the project root directory to `frontend` and `VITE_API_URL` to the backend URL). Vercel does not run Java directly: host the backend image from `backend/Dockerfile` on Vercel's Container Runtime (beta) or any Docker host (Render, Fly.io) with a Postgres database, and set `CORS_ORIGINS` to the Vercel domain.

## Roadmap

Daily and plan-vs-actual model types with cumulative columns, row-level records, nomenclator-driven rows, per-entity role assignments, event models, import from Excel, change history.

## License

[MIT](LICENSE)
