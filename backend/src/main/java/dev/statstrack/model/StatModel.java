package dev.statstrack.model;

import dev.statstrack.model.Enums.Periodicity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.TenantId;

@Entity @Table(name = "stat_model") @Getter @Setter @NoArgsConstructor
public class StatModel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    private String code;
    private String name;
    @Enumerated(EnumType.STRING) private Periodicity periodicity;
    @Enumerated(EnumType.STRING) private Enums.Shape shape = Enums.Shape.GRID;
    public StatModel(String code, String name, Periodicity p) { this.code = code; this.name = name; this.periodicity = p; }
}
