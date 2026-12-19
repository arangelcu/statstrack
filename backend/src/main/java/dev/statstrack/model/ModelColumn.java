package dev.statstrack.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.TenantId;

/** A column of the statistical table: a category. If {@code formula} is set the cell is computed, not typed. */
@Entity @Table(name = "model_column") @Getter @Setter @NoArgsConstructor
public class ModelColumn {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "version_id") private Long versionId;
    private String code;
    private String name;
    @Column(name = "sort_order") private int sortOrder;
    private String formula;
    @Column(name = "data_type") private String dataType = "NUMBER";
    /** If set, the cell is the running total of column {@code accumulateOf} over earlier periods (same year when scope is YEAR). */
    @Column(name = "accumulate_of") private String accumulateOf;
    @Column(name = "accumulate_scope") private String accumulateScope;
}
