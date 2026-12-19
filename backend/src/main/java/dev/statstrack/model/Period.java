package dev.statstrack.model;

import dev.statstrack.model.Enums.PeriodStatus;
import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;
import org.hibernate.annotations.TenantId;

@Entity @Table(name = "stat_period") @Getter @Setter @NoArgsConstructor
public class Period {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "model_id") private Long modelId;
    private String label;
    @Column(name = "start_date") private LocalDate startDate;
    @Column(name = "end_date") private LocalDate endDate;
    @Column(name = "due_date") private LocalDate dueDate;
    @Enumerated(EnumType.STRING) private PeriodStatus status = PeriodStatus.OPEN;
}
