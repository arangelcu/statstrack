package dev.statstrack.common;

import dev.statstrack.security.*;
import dev.statstrack.tenant.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the "system" tenant (superadmin) and a "demo" tenant on first start. */
@Component
public class DemoDataSeeder implements ApplicationRunner {
    private final TenantRepository tenants;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final boolean enabled;
    private final String adminPassword;

    public DemoDataSeeder(TenantRepository tenants, AppUserRepository users, PasswordEncoder encoder,
                          @Value("${statstrack.seed.enabled:true}") boolean enabled,
                          @Value("${statstrack.seed.admin-password:admin123}") String adminPassword) {
        this.tenants = tenants; this.users = users; this.encoder = encoder;
        this.enabled = enabled; this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) return;
        seed("system", "Platform", "superadmin", Role.SUPERADMIN, "Super Admin");
        seed("demo", "Demo organization", "admin", Role.ADMIN, "Demo Admin");
    }

    private void seed(String code, String name, String user, Role role, String display) {
        if (tenants.findByCode(code).isPresent()) return;
        tenants.save(new Tenant(code, name, "es"));
        TenantContext.set(code);
        try {
            users.save(new AppUser(user, encoder.encode(adminPassword), display, role));
        } finally {
            TenantContext.clear();
        }
    }
}
