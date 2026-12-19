package dev.statstrack.model;

import dev.statstrack.model.Enums.SubmissionStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.TenantId;

@Entity @Table(name = "submission") @Getter @Setter @NoArgsConstructor
public class Submission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "period_id") private Long periodId;
    @Column(name = "entity_id") private Long entityId;
    @Column(name = "version_id") private Long versionId;
    @Enumerated(EnumType.STRING) private SubmissionStatus status = SubmissionStatus.DRAFT;
    private String comment;
}
