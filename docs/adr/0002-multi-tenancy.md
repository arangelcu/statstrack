# ADR 0002: Multi-tenancy by discriminator column

**Status:** accepted

Every business table has `tenant_id`, filtered automatically by Hibernate's `@TenantId`. The tenant comes from the JWT (`tenant` claim) and is placed in a thread-local by `TenantFilter`; login takes the tenant code explicitly. A tenant-scoped query can never read another tenant's rows, even if a developer forgets a `where`.

Trade-off: one shared schema is cheap to operate; per-tenant schemas would isolate more strongly but cost migrations per tenant.
