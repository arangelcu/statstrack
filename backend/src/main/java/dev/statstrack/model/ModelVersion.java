package dev.statstrack.model;

import dev.statstrack.model.Enums.VersionStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
import org.hibernate.annotations.TenantId;

@Entity @Table(name = "model_version") @Getter @Setter @NoArgsConstructor
public class ModelVersion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "model_id") private Long modelId;
    private int number;
    @Enumerated(EnumType.STRING) private VersionStatus status;
    @Column(name = "published_at") private LocalDateTime publishedAt;
    public ModelVersion(Long modelId, int number) { this.modelId = modelId; this.number = number; this.status = VersionStatus.DRAFT; }
}
