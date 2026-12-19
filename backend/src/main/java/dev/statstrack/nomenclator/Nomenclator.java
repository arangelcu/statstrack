package dev.statstrack.nomenclator;

import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;

@Entity
@Table(name = "nomenclator")
public class Nomenclator {
    public enum Structure { LINEAR, TREE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(nullable = false) private String code;
    @Column(nullable = false) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private Structure structure;

    protected Nomenclator() {}
    public Nomenclator(String code, String name, Structure structure) {
        this.code = code; this.name = name; this.structure = structure;
    }
    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public Structure getStructure() { return structure; }
    public void setName(String name) { this.name = name; }
}
