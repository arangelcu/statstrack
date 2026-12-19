package dev.statstrack.audit;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class AuditService {
    private final ChangeLogRepository repo;

    public AuditService(ChangeLogRepository repo) { this.repo = repo; }

    /** A successful write request, recorded by {@link AuditInterceptor}. Request bodies are never stored. */
    public void request(String method, String path, int status) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) return;
        repo.save(new ChangeLog(jwt.getClaim("uid"), jwt.getSubject(), "REQUEST", method, path, status, null, null));
    }

    /** Before/after values of the cells one save changed; one line per cell. */
    public void cells(String summary, List<String> lines) {
        if (lines.isEmpty()) return;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Long uid = null; String name = null;
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) { uid = jwt.getClaim("uid"); name = jwt.getSubject(); }
        repo.save(new ChangeLog(uid, name, "CELLS", null, null, null, summary, String.join("\n", lines)));
    }
}
