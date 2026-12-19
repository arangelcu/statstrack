package dev.statstrack.security;

import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;

@Entity
@Table(name = "app_user")
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false)
    private String tenantId;
    @Column(nullable = false) private String username;
    @Column(name = "password_hash", nullable = false) private String passwordHash;
    @Column(name = "display_name", nullable = false) private String displayName;
    private String email;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Role role;
    private String locale;
    @Column(name = "entity_id") private Long entityId;
    @Column(nullable = false) private boolean active = true;

    protected AppUser() {}
    public AppUser(String username, String passwordHash, String displayName, Role role) {
        this.username = username; this.passwordHash = passwordHash;
        this.displayName = displayName; this.role = role;
    }
    public Long getId() { return id; }
    public String getTenantId() { return tenantId; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getDisplayName() { return displayName; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
    public String getLocale() { return locale; }
    public boolean isActive() { return active; }
    public Long getEntityId() { return entityId; }
    public void setEntityId(Long e) { this.entityId = e; }
    public void setEmail(String email) { this.email = email; }
    public void setLocale(String locale) { this.locale = locale; }
    public void setActive(boolean active) { this.active = active; }
    public void setDisplayName(String d) { this.displayName = d; }
    public void setRole(Role r) { this.role = r; }
    public void setPasswordHash(String h) { this.passwordHash = h; }
}
