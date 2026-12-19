package dev.statstrack.model;

import dev.statstrack.model.Enums.AssignMode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.TenantId;

@Entity @Table(name = "model_assignment") @Getter @Setter @NoArgsConstructor
public class Assignment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "model_id") private Long modelId;
    @Column(name = "entity_id") private Long entityId;
    @Enumerated(EnumType.STRING) private AssignMode mode;
    public Assignment(Long modelId, Long entityId, AssignMode mode) { this.modelId = modelId; this.entityId = entityId; this.mode = mode; }
}
