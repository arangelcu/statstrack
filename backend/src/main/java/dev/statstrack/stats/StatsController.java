package dev.statstrack.stats;

import dev.statstrack.stats.StatsService.*;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stats")
public class StatsController {
    public record SaveForm(@NotNull List<CellInput> cells) {}
    public record ReviewForm(String comment) {}
    public record RecordsForm(@NotNull List<RecordInput> records) {}

    private final StatsService service;
    public StatsController(StatsService service) { this.service = service; }

    private static Long uid(Jwt t) { return t.getClaim("uid"); }

    @GetMapping("/inbox")
    public List<InboxItem> inbox(@AuthenticationPrincipal Jwt t) { return service.inbox(uid(t)); }

    @GetMapping("/entry")
    public Grid entry(@AuthenticationPrincipal Jwt t, @RequestParam Long periodId, @RequestParam Long entityId) {
        return service.entry(uid(t), periodId, entityId);
    }

    @PostMapping("/entry/start")
    public Grid start(@AuthenticationPrincipal Jwt t, @RequestParam Long periodId, @RequestParam Long entityId) {
        return service.start(uid(t), periodId, entityId);
    }

    @PutMapping("/submissions/{id}/values")
    public Grid save(@AuthenticationPrincipal Jwt t, @PathVariable Long id, @RequestBody SaveForm f) {
        return service.save(uid(t), id, f.cells());
    }

    @PutMapping("/submissions/{id}/records")
    public Grid saveRecords(@AuthenticationPrincipal Jwt t, @PathVariable Long id, @RequestBody RecordsForm f) {
        return service.saveRecords(uid(t), id, f.records());
    }

    @PostMapping("/submissions/{id}/import")
    public StatsService.ImportReport importGrid(@AuthenticationPrincipal Jwt t, @PathVariable Long id,
                                                @RequestParam("file") org.springframework.web.multipart.MultipartFile file) throws java.io.IOException {
        return service.importGrid(uid(t), id, file.getBytes());
    }

    @PostMapping("/submissions/{id}/submit")
    public Grid submit(@AuthenticationPrincipal Jwt t, @PathVariable Long id) { return service.transition(uid(t), id, "submit", null); }

    @PostMapping("/submissions/{id}/approve")
    public Grid approve(@AuthenticationPrincipal Jwt t, @PathVariable Long id, @RequestBody(required = false) ReviewForm f) {
        return service.transition(uid(t), id, "approve", f == null ? null : f.comment());
    }

    @PostMapping("/submissions/{id}/return")
    public Grid reject(@AuthenticationPrincipal Jwt t, @PathVariable Long id, @RequestBody(required = false) ReviewForm f) {
        return service.transition(uid(t), id, "return", f == null ? null : f.comment());
    }

    @GetMapping("/monthly-summary")
    public Grid monthly(@AuthenticationPrincipal Jwt t, @RequestParam Long modelId, @RequestParam String month, @RequestParam Long entityId) {
        return service.monthlySummary(uid(t), modelId, month, entityId);
    }

    @GetMapping("/summary")
    public Grid summary(@AuthenticationPrincipal Jwt t, @RequestParam Long periodId, @RequestParam Long entityId) {
        return service.summary(uid(t), periodId, entityId);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal Jwt t, @RequestParam Long periodId, @RequestParam Long entityId) {
        Grid g = service.summary(uid(t), periodId, entityId);
        byte[] xlsx = ExcelExporter.export("Summary", g);
        return ResponseEntity.ok()
            .header("Content-Disposition", ContentDisposition.attachment().filename("statstrack-" + periodId + "-" + entityId + ".xlsx").build().toString())
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(xlsx);
    }
}
