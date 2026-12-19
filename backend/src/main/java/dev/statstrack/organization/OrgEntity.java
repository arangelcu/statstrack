package dev.statstrack.organization;

import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;

/** A node of the organization tree. {@code path} is materialized as /1/4/17/ for fast descendant queries. */
@Entity
@Table(name = "org_entity")
public class OrgEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "type_id", nullable = false) private Long typeId;
    @Column(name = "parent_id") private Long parentId;
    @Column(nullable = false) private String code;
    @Column(nullable = false) private String name;
    @Column(nullable = false) private String path = "/";
    @Column(nullable = false) private int level;
    @Column(nullable = false) private boolean active = true;

    protected OrgEntity() {}
    public OrgEntity(Long typeId, Long parentId, String code, String name) {
        this.typeId = typeId; this.parentId = parentId; this.code = code; this.name = name;
    }
    public Long getId() { return id; }
    public Long getTypeId() { return typeId; }
    public Long getParentId() { return parentId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getPath() { return path; }
    public int getLevel() { return level; }
    public boolean isActive() { return active; }
    public void setTypeId(Long t) { this.typeId = t; }
    public void setParentId(Long p) { this.parentId = p; }
    public void setCode(String c) { this.code = c; }
    public void setName(String n) { this.name = n; }
    public void setPath(String p) { this.path = p; }
    public void setLevel(int l) { this.level = l; }
    public void setActive(boolean a) { this.active = a; }
}
