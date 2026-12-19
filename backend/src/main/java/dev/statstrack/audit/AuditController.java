package dev.statstrack.audit;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/audit")
@PreAuthorize("hasAnyRole('ADMIN','SUPERADMIN')")
public class AuditController {
    public record Entry(Long id, Instant at, String username, String kind, String method, String path, Integer status, String summary, String detail) {}
    public record PageDto(List<Entry> items, long total, int page, int size) {}

    private final ChangeLogRepository repo;

    public AuditController(ChangeLogRepository repo) { this.repo = repo; }

    @GetMapping
    public PageDto list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size, @RequestParam(required = false) String username) {
        PageRequest pr = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200));
        var result = username == null || username.isBlank() ? repo.findAllByOrderByIdDesc(pr) : repo.findByUsernameOrderByIdDesc(username.trim(), pr);
        return new PageDto(result.map(c -> new Entry(c.getId(), c.getOccurredAt(), c.getUsername(), c.getKind(), c.getMethod(), c.getPath(), c.getStatus(), c.getSummary(), c.getDetail())).toList(),
            result.getTotalElements(), pr.getPageNumber(), pr.getPageSize());
    }
}
