package dev.statstrack.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;
import org.hibernate.annotations.TenantId;

@Entity @Table(name = "cell_value") @Getter @Setter @NoArgsConstructor
public class CellValue {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "submission_id") private Long submissionId;
    @Column(name = "row_id") private Long rowId;
    @Column(name = "column_id") private Long columnId;
    @Column(name = "value_number") private BigDecimal value;
    public CellValue(Long submissionId, Long rowId, Long columnId, BigDecimal value) {
        this.submissionId = submissionId; this.rowId = rowId; this.columnId = columnId; this.value = value;
    }
}
