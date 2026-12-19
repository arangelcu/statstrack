package dev.statstrack.security;

import dev.statstrack.tenant.Tenant;
import dev.statstrack.tenant.TenantContext;
import dev.statstrack.tenant.TenantRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public record LoginRequest(@NotBlank String tenant, @NotBlank String username, @NotBlank String password) {}
    public record UserInfo(Long id, String tenant, String username, String displayName, Role role, String locale) {}
    public record ProfileForm(@NotBlank @jakarta.validation.constraints.Size(max = 200) String displayName,
                              @jakarta.validation.constraints.Pattern(regexp = "es|en") String locale,
                              String currentPassword,
                              @jakarta.validation.constraints.Size(min = 8, max = 100) String newPassword) {}
    public record LoginResponse(String token, UserInfo user) {}

    private final TenantRepository tenants;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(TenantRepository tenants, AppUserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.tenants = tenants; this.users = users; this.encoder = encoder; this.jwt = jwt;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        Tenant tenant = tenants.findByCode(req.tenant()).filter(Tenant::isActive).orElseThrow(AuthController::bad);
        TenantContext.set(tenant.getCode());
        try {
            AppUser u = users.findByUsername(req.username()).filter(AppUser::isActive).orElseThrow(AuthController::bad);
            if (!encoder.matches(req.password(), u.getPasswordHash())) throw bad();
            return new LoginResponse(jwt.issue(u), info(u, tenant));
        } finally {
            TenantContext.clear();
        }
    }

    @GetMapping("/me")
    public UserInfo me(@AuthenticationPrincipal Jwt token) {
        AppUser u = users.findById(token.getClaim("uid")).orElseThrow(AuthController::bad);
        Tenant t = tenants.findByCode(u.getTenantId()).orElseThrow(AuthController::bad);
        return info(u, t);
    }

    /** Own profile: display name, language and, when the current password is given, a new password. */
    @PutMapping("/me")
    @org.springframework.transaction.annotation.Transactional
    public UserInfo updateMe(@AuthenticationPrincipal Jwt token, @Valid @RequestBody ProfileForm f) {
        AppUser u = users.findById(token.<Long>getClaim("uid")).orElseThrow(AuthController::bad);
        u.setDisplayName(f.displayName());
        if (f.locale() != null) u.setLocale(f.locale());
        if (f.newPassword() != null) {
            if (f.currentPassword() == null || !encoder.matches(f.currentPassword(), u.getPasswordHash()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "password.wrong");
            u.setPasswordHash(encoder.encode(f.newPassword()));
        }
        return info(u, tenants.findByCode(u.getTenantId()).orElseThrow(AuthController::bad));
    }

    private static UserInfo info(AppUser u, Tenant t) {
        String locale = u.getLocale() != null ? u.getLocale() : t.getDefaultLocale();
        return new UserInfo(u.getId(), t.getCode(), u.getUsername(), u.getDisplayName(), u.getRole(), locale);
    }

    private static ResponseStatusException bad() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    }
}
