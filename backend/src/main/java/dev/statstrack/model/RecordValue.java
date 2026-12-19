package dev.statstrack.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;
import org.hibernate.annotations.TenantId;

@Entity @Table(name = "record_value") @Getter @Setter @NoArgsConstructor
public class RecordValue {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "record_id") private Long recordId;
    @Column(name = "column_id") private Long columnId;
    @Column(name = "value_number") private BigDecimal valueNumber;
    @Column(name = "value_text") private String valueText;
    public RecordValue(Long recordId, Long columnId, BigDecimal n, String t) { this.recordId = recordId; this.columnId = columnId; this.valueNumber = n; this.valueText = t; }
}
