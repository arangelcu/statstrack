package dev.statstrack.common;

import dev.statstrack.model.*;
import dev.statstrack.model.Enums.*;
import dev.statstrack.model.ModelService.*;
import dev.statstrack.model.Repos.*;
import dev.statstrack.organization.*;
import dev.statstrack.security.*;
import dev.statstrack.tenant.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the "system" tenant (superadmin) and a "demo" tenant on first start. */
@Component
public class DemoDataSeeder implements ApplicationRunner {
    private final TenantRepository tenants;
    private final AppUserRepository users;
    private final UserScopeRepository scopes;
    private final PasswordEncoder encoder;
    private final boolean enabled;
    private final String adminPassword;
    private final String demoPassword;
    private final EntityTypeRepository types;
    private final OrgEntityRepository entities;
    private final Models models;
    private final ModelService modelService;
    private final Assignments assignments;
    private final Periods periods;
    private final Submissions submissions;
    private final Cells cells;
    private final JdbcTemplate jdbc;
    private final boolean resetData;
    private final boolean history;
    private final String extraAdmin;
    private final String extraAdminPassword;

    public DemoDataSeeder(TenantRepository tenants, AppUserRepository users, UserScopeRepository scopes, PasswordEncoder encoder,
                          EntityTypeRepository types, OrgEntityRepository entities, Models models,
                          ModelService modelService, Assignments assignments, Periods periods, Submissions submissions, Cells cells, JdbcTemplate jdbc,
                          @Value("${statstrack.seed.reset:false}") boolean resetData,
                          @Value("${statstrack.seed.history:true}") boolean history,
                          @Value("${statstrack.seed.extra-admin:}") String extraAdmin,
                          @Value("${statstrack.seed.extra-admin-password:}") String extraAdminPassword,
                          @Value("${statstrack.seed.enabled:true}") boolean enabled,
                          @Value("${statstrack.seed.admin-password:admin123}") String adminPassword,
                          @Value("${statstrack.seed.demo-password:admin123}") String demoPassword) {
        this.tenants = tenants; this.users = users; this.scopes = scopes; this.encoder = encoder;
        this.enabled = enabled; this.adminPassword = adminPassword; this.demoPassword = demoPassword;
        this.types = types; this.entities = entities; this.models = models;
        this.modelService = modelService; this.assignments = assignments; this.periods = periods; this.submissions = submissions; this.cells = cells;
        this.jdbc = jdbc; this.resetData = resetData; this.history = history; this.extraAdmin = extraAdmin; this.extraAdminPassword = extraAdminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) return;
        if (resetData) resetAllData();
        seed("system", "Platform", "superadmin", Role.SUPERADMIN, "Super Admin");
        if (seed("demo", "Demo organization", "admin", Role.ADMIN, "Demo Admin")) seedDemoTenant();
        ensureExtraAdmin();
    }

    /**
     * Optional extra administrator for the demo tenant (SEED_EXTRA_ADMIN / SEED_EXTRA_ADMIN_PASSWORD). It is created at
     * startup when missing, so it also works on a database that is already seeded, and keeps the credentials out of the repo.
     */
    private void ensureExtraAdmin() {
        if (extraAdmin == null || extraAdmin.isBlank() || extraAdminPassword == null || extraAdminPassword.isBlank()) return;
        TenantContext.set("demo");
        try {
            if (users.findByUsername(extraAdmin).isEmpty())
                users.save(new AppUser(extraAdmin, encoder.encode(extraAdminPassword), extraAdmin, Role.ADMIN));
        } finally {
            TenantContext.clear();
        }
    }

    /** One-off (SEED_RESET=true): empties every table except Flyway's history so the seed rebuilds the demo (PostgreSQL only). */
    private void resetAllData() {
        List<String> tables = jdbc.queryForList(
            "select tablename from pg_tables where schemaname = current_schema() and tablename not like 'flyway%'", String.class);
        if (!tables.isEmpty())
            jdbc.execute("truncate table " + String.join(", ", tables.stream().map(t -> "\"" + t + "\"").toList()) + " restart identity cascade");
    }

    /** A small dairy corporation: root -> two farms, one monthly production model, an open period, one reporter each. */
    private void seedDemoTenant() {
        TenantContext.set("demo");
        try {
            EntityType corp = types.save(new EntityType("CORP", "Corporation"));
            EntityType farm = types.save(new EntityType("FARM", "Farm"));
            OrgEntity root = entities.save(new OrgEntity(corp.getId(), null, "CORP", "Dairy Corporation"));
            root.setPath("/" + root.getId() + "/");
            OrgEntity north = child(farm, root, "NORTH", "North Farm");
            OrgEntity south = child(farm, root, "SOUTH", "South Farm");
            users.save(new AppUser("designer", encoder.encode(demoPassword), "Model designer", Role.DESIGNER));
            user("corp", "Corporate analyst", root.getId());
            user("north", "North farm reporter", north.getId());
            user("south", "South farm reporter", south.getId());

            StatModel m = models.save(new StatModel("MILK", "Monthly milk production", Periodicity.M));
            modelService.saveStructure(m.getId(), List.of(
                new RowSpec("MILK_L", "Milk produced", "L", null, Aggregation.SUM),
                new RowSpec("COWS", "Cows in production", "heads", null, Aggregation.SUM),
                new RowSpec("PRICE", "Average sale price", "USD/L", null, Aggregation.AVG)),
                List.of(new ColumnSpec("PLAN", "Plan", null, null, null, null), new ColumnSpec("REAL", "Real", null, null, null, null),
                        new ColumnSpec("PCT", "% compliance", "[REAL] / [PLAN] * 100", null, null, null),
                        new ColumnSpec("REAL_YTD", "Real YTD", null, "REAL", "YEAR", null),
                        new ColumnSpec("PLAN_YTD", "Plan YTD", null, "PLAN", "YEAR", null),
                        new ColumnSpec("PCT_YTD", "% YTD", "[REAL_YTD] / [PLAN_YTD] * 100", null, null, null),
                        new ColumnSpec("REAL_LY", "Real same month last year", null, "REAL", "PREV_YEAR", null)));
            modelService.publish(m.getId());
            assignments.save(new Assignment(m.getId(), root.getId(), AssignMode.DESCENDANTS));
            StatModel inc = new StatModel("INCIDENTS", "Incident log", Periodicity.M);
            inc.setShape(Shape.RECORDS);
            inc = models.save(inc);
            modelService.saveStructure(inc.getId(), List.of(), List.of(
                new ColumnSpec("WHAT", "Description", null, null, null, "TEXT"),
                new ColumnSpec("WHEN", "Date", null, null, null, "DATE"),
                new ColumnSpec("COST", "Cost (USD)", null, null, null, "NUMBER")));
            modelService.publish(inc.getId());
            assignments.save(new Assignment(inc.getId(), root.getId(), AssignMode.DESCENDANTS));
            Period ip = new Period();
            ip.setModelId(inc.getId()); ip.setLabel("2026-11");
            ip.setStartDate(LocalDate.of(2026, 11, 1)); ip.setEndDate(LocalDate.of(2026, 11, 30)); ip.setDueDate(LocalDate.of(2026, 12, 5));
            periods.save(ip);
            Period p = new Period();
            p.setModelId(m.getId()); p.setLabel("2026-11");
            p.setStartDate(LocalDate.of(2026, 11, 1)); p.setEndDate(LocalDate.of(2026, 11, 30)); p.setDueDate(LocalDate.of(2026, 12, 5));
            periods.save(p);
            if (history) seedHistory(m, north, south);
        } finally {
            TenantContext.clear();
        }
    }

    /** Six closed, approved months of plan vs. real data so charts, year-to-date columns and trends have something to show. */
    private void seedHistory(StatModel m, OrgEntity north, OrgEntity south) {
        Structure st = modelService.structure(modelService.published(m.getId()).orElseThrow());
        ModelColumn plan = st.columns().stream().filter(c -> "PLAN".equals(c.getCode())).findFirst().orElseThrow();
        ModelColumn real = st.columns().stream().filter(c -> "REAL".equals(c.getCode())).findFirst().orElseThrow();
        int month = 0;
        for (LocalDate start = LocalDate.of(2026, 5, 1); start.isBefore(LocalDate.of(2026, 11, 1)); start = start.plusMonths(1)) {
            month++;
            Period p = new Period();
            p.setModelId(m.getId()); p.setLabel(start.getYear() + "-" + String.format("%02d", start.getMonthValue()));
            p.setStartDate(start); p.setEndDate(start.plusMonths(1).minusDays(1)); p.setDueDate(start.plusMonths(1).plusDays(5));
            p.setStatus(PeriodStatus.CLOSED);
            p = periods.save(p);
            int k = month;
            for (OrgEntity e : List.of(north, south)) {
                boolean n = e == north;
                Submission sub = new Submission();
                sub.setPeriodId(p.getId()); sub.setEntityId(e.getId()); sub.setVersionId(st.version().getId()); sub.setStatus(SubmissionStatus.APPROVED);
                sub = submissions.save(sub);
                for (ModelRow r : st.rows()) {
                    double base = switch (r.getCode()) { case "MILK_L" -> n ? 1000 : 600; case "COWS" -> n ? 40 : 25; default -> 0.45; };
                    double planV = base + (r.getCode().equals("PRICE") ? 0.01 * k : base * 0.02 * k);
                    double realV = planV * (0.9 + 0.03 * ((k + (n ? 0 : 2)) % 5));
                    cells.save(new CellValue(sub.getId(), r.getId(), plan.getId(), java.math.BigDecimal.valueOf(Math.round(planV * 100) / 100.0)));
                    cells.save(new CellValue(sub.getId(), r.getId(), real.getId(), java.math.BigDecimal.valueOf(Math.round(realV * 100) / 100.0)));
                }
            }
        }
    }

    private OrgEntity child(EntityType t, OrgEntity parent, String code, String name) {
        OrgEntity e = entities.save(new OrgEntity(t.getId(), parent.getId(), code, name));
        e.setPath(parent.getPath() + e.getId() + "/");
        e.setLevel(parent.getLevel() + 1);
        return entities.save(e);
    }

    private void user(String username, String display, Long entityId) {
        AppUser u = new AppUser(username, encoder.encode(demoPassword), display, Role.REPORTER);
        u.setEntityId(entityId);
        u = users.save(u);
        scopes.save(new UserScope(u.getId(), entityId, ScopeRole.REPORTER, false));
        scopes.save(new UserScope(u.getId(), entityId, ScopeRole.REVIEWER, true));
    }

    private boolean seed(String code, String name, String user, Role role, String display) {
        if (tenants.findByCode(code).isPresent()) return false;
        tenants.save(new Tenant(code, name, "es"));
        dev.statstrack.nomenclator.DefaultNomenclators.ensureFor(jdbc, code);
        TenantContext.set(code);
        try {
            users.save(new AppUser(user, encoder.encode(adminPassword), display, role));
        } finally {
            TenantContext.clear();
        }
        return true;
    }
}
