package dev.statstrack.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.TenantId;

/** One free row of a RECORDS-shaped submission. Its typed values live in {@link RecordValue}. */
@Entity @Table(name = "submission_record") @Getter @Setter @NoArgsConstructor
public class SubmissionRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false) private String tenantId;
    @Column(name = "submission_id") private Long submissionId;
    private int position;
    public SubmissionRecord(Long submissionId, int position) { this.submissionId = submissionId; this.position = position; }
}
