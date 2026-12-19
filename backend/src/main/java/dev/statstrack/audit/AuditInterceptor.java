package dev.statstrack.audit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;
import org.springframework.web.servlet.HandlerInterceptor;

/** Records every successful POST/PUT/DELETE under /api (except login) with who did it. */
public class AuditInterceptor implements HandlerInterceptor {
    private static final Set<String> WRITES = Set.of("POST", "PUT", "DELETE");
    private final AuditService audit;

    public AuditInterceptor(AuditService audit) { this.audit = audit; }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
        String path = req.getRequestURI();
        if (ex != null || res.getStatus() >= 400 || !WRITES.contains(req.getMethod())) return;
        if (!path.startsWith("/api/") || path.equals("/api/auth/login")) return;
        try { audit.request(req.getMethod(), path, res.getStatus()); } catch (RuntimeException ignored) { /* auditing must never break a request */ }
    }
}
