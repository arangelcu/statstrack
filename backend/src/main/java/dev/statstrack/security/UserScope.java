package dev.statstrack.security;

import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;

@Entity
@Table(name = "user_scope")
public class UserScope {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false)
    private String tenantId;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(name = "entity_id", nullable = false) private Long entityId;
    @Enumerated(EnumType.STRING) @Column(name = "scope_role", nullable = false) private ScopeRole scopeRole;
    @Column(name = "include_descendants", nullable = false) private boolean includeDescendants;

    protected UserScope() {}
    public UserScope(Long userId, Long entityId, ScopeRole scopeRole, boolean includeDescendants) {
        this.userId = userId; this.entityId = entityId; this.scopeRole = scopeRole; this.includeDescendants = includeDescendants;
    }
    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getEntityId() { return entityId; }
    public ScopeRole getScopeRole() { return scopeRole; }
    public boolean isIncludeDescendants() { return includeDescendants; }
}
