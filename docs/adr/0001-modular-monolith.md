# ADR 0001: Modular monolith with a single narrow fact table

**Status:** accepted

One Spring Boot application split by package (`security`, `tenant`, `nomenclator`, `organization`, `model`, `stats`) plus one React SPA. It is simpler to deploy and explain than microservices, and the package boundaries allow splitting later.

Captured data lives in one narrow table (`cell_value`: submission × row × column → `NUMERIC(19,4)`), not one table per model. A new model never changes the schema, and consolidation is a group-by over the entity's materialized path.
