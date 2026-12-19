package dev.statstrack.nomenclator;

import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;

@Entity
@Table(name = "nomenclator_item")
public class NomenclatorItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "nomenclator_id", nullable = false, updatable = false) private Long nomenclatorId;
    @Column(name = "parent_id") private Long parentId;
    @Column(nullable = false) private String code;
    @Column(nullable = false) private String name;
    @Column(name = "sort_order", nullable = false) private int sortOrder;
    @Column(nullable = false) private String path = "/";
    @Column(nullable = false) private boolean active = true;

    protected NomenclatorItem() {}
    public NomenclatorItem(Long nomenclatorId, Long parentId, String code, String name, int sortOrder) {
        this.nomenclatorId = nomenclatorId; this.parentId = parentId;
        this.code = code; this.name = name; this.sortOrder = sortOrder;
    }
    public Long getId() { return id; }
    public Long getNomenclatorId() { return nomenclatorId; }
    public Long getParentId() { return parentId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public int getSortOrder() { return sortOrder; }
    public String getPath() { return path; }
    public boolean isActive() { return active; }
    public void setPath(String path) { this.path = path; }
    public void setName(String name) { this.name = name; }
    public void setCode(String code) { this.code = code; }
    public void setSortOrder(int s) { this.sortOrder = s; }
    public void setActive(boolean a) { this.active = a; }
}
