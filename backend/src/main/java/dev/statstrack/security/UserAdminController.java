package dev.statstrack.security;

import dev.statstrack.tenant.Tenant;
import dev.statstrack.tenant.TenantRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** User and scope administration inside the caller's tenant, plus tenant creation for superadmins. */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('ADMIN','SUPERADMIN')")
public class UserAdminController {
    public record ScopeDto(@NotNull Long entityId, @NotNull ScopeRole scopeRole, boolean includeDescendants) {}
    public record UserDto(Long id, String username, String displayName, String email, Role role, boolean active, List<ScopeDto> scopes) {}
    public record UserForm(@NotBlank @Size(max = 80) String username, @NotBlank @Size(max = 200) String displayName,
                           @Size(max = 200) String email, @NotNull Role role, @Size(min = 8, max = 100) String password,
                           Boolean active, List<@Valid ScopeDto> scopes) {}
    public record TenantForm(@NotBlank @Pattern(regexp = "[a-z0-9-]{2,40}") String code, @NotBlank String name,
                             @NotBlank @Size(max = 80) String adminUsername, @NotBlank @Size(min = 8, max = 100) String adminPassword) {}

    private final AppUserRepository users;
    private final UserScopeRepository scopes;
    private final TenantRepository tenants;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;

    public UserAdminController(AppUserRepository users, UserScopeRepository scopes, TenantRepository tenants, PasswordEncoder encoder, JdbcTemplate jdbc) {
        this.jdbc = jdbc; this.users = users; this.scopes = scopes; this.tenants = tenants; this.encoder = encoder;
    }

    @GetMapping("/users")
    @Transactional(readOnly = true)
    public List<UserDto> list() { return users.findAllByOrderByUsername().stream().map(this::dto).toList(); }

    @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UserDto create(@AuthenticationPrincipal Jwt t, @Valid @RequestBody UserForm f) {
        checkRole(t, f.role());
        if (f.password() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "user.passwordRequired");
        if (users.findByUsername(f.username()).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT, "code.duplicate");
        AppUser u = users.save(new AppUser(f.username(), encoder.encode(f.password()), f.displayName(), f.role()));
        u.setEmail(f.email());
        saveScopes(u, f.scopes());
        return dto(u);
    }

    @PutMapping("/users/{id}")
    @Transactional
    public UserDto update(@AuthenticationPrincipal Jwt t, @PathVariable Long id, @Valid @RequestBody UserForm f) {
        AppUser u = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        checkRole(t, f.role());
        if (u.getRole() == Role.SUPERADMIN && !isSuper(t)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        boolean self = u.getId().equals(t.<Long>getClaim("uid"));
        if (self && (Boolean.FALSE.equals(f.active()) || f.role() != u.getRole())) throw new ResponseStatusException(HttpStatus.CONFLICT, "user.self");
        u.setDisplayName(f.displayName());
        u.setEmail(f.email());
        u.setRole(f.role());
        if (f.active() != null) u.setActive(f.active());
        if (f.password() != null) u.setPasswordHash(encoder.encode(f.password()));
        saveScopes(u, f.scopes());
        return dto(u);
    }

    @PostMapping("/tenants") @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SUPERADMIN')")
    @Transactional
    public Tenant createTenant(@Valid @RequestBody TenantForm f) {
        if (tenants.findByCode(f.code()).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT, "code.duplicate");
        Tenant created = tenants.save(new Tenant(f.code(), f.name(), "es"));
        // The session is bound to the caller's tenant, so the new tenant's first admin is inserted with plain SQL.
        jdbc.update("insert into app_user (tenant_id, username, password_hash, display_name, role, active) values (?, ?, ?, ?, 'ADMIN', true)",
            f.code(), f.adminUsername(), encoder.encode(f.adminPassword()), f.adminUsername());
        dev.statstrack.nomenclator.DefaultNomenclators.ensureFor(jdbc, f.code());
        return created;
    }

    @GetMapping("/tenants")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public List<Tenant> tenants() { return tenants.findAll(); }

    private void saveScopes(AppUser u, List<ScopeDto> list) {
        scopes.deleteByUserId(u.getId());
        scopes.flush();
        if (list == null || u.getRole() == Role.ADMIN || u.getRole() == Role.SUPERADMIN) return;
        for (ScopeDto s : list) scopes.save(new UserScope(u.getId(), s.entityId(), s.scopeRole(), s.includeDescendants()));
    }

    private boolean isSuper(Jwt t) { return "SUPERADMIN".equals(t.getClaim("role")); }
    private void checkRole(Jwt t, Role role) {
        if (role == Role.SUPERADMIN && !isSuper(t)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    private UserDto dto(AppUser u) {
        List<ScopeDto> sc = scopes.findByUserId(u.getId()).stream().map(s -> new ScopeDto(s.getEntityId(), s.getScopeRole(), s.isIncludeDescendants())).toList();
        return new UserDto(u.getId(), u.getUsername(), u.getDisplayName(), u.getEmail(), u.getRole(), u.isActive(), sc);
    }
}
