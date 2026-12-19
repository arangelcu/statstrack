package dev.statstrack.model;

import dev.statstrack.model.Enums.Aggregation;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.TenantId;

/** A row of the statistical table: an indicator (optionally nested under a parent indicator). */
@Entity @Table(name = "model_row") @Getter @Setter @NoArgsConstructor
public class ModelRow {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "version_id") private Long versionId;
    @Column(name = "parent_id") private Long parentId;
    private String code;
    private String name;
    private String unit;
    /** Set when the indicator was imported from a nomenclator item. */
    @Column(name = "nomenclator_item_id") private Long nomenclatorItemId;
    @Column(name = "sort_order") private int sortOrder;
    @Enumerated(EnumType.STRING) private Aggregation aggregation = Aggregation.SUM;
}
