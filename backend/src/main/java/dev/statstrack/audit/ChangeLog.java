package dev.statstrack.audit;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.TenantId;

/** One audited event: either a successful write request (REQUEST) or a before/after cell diff (CELLS). */
@Entity
@Table(name = "change_log")
public class ChangeLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @TenantId @Column(name = "tenant_id", nullable = false, updatable = false)
    private String tenantId;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt = Instant.now();
    @Column(name = "user_id") private Long userId;
    private String username;
    @Column(nullable = false) private String kind;
    private String method;
    private String path;
    private Integer status;
    private String summary;
    @Column(columnDefinition = "text") private String detail;

    protected ChangeLog() {}
    public ChangeLog(Long userId, String username, String kind, String method, String path, Integer status, String summary, String detail) {
        this.userId = userId; this.username = username; this.kind = kind; this.method = method; this.path = path;
        this.status = status; this.summary = summary; this.detail = detail;
    }
    public Long getId() { return id; }
    public Instant getOccurredAt() { return occurredAt; }
    public Long getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getKind() { return kind; }
    public String getMethod() { return method; }
    public String getPath() { return path; }
    public Integer getStatus() { return status; }
    public String getSummary() { return summary; }
    public String getDetail() { return detail; }
}
