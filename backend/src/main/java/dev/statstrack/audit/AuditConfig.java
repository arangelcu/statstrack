package dev.statstrack.audit;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AuditConfig implements WebMvcConfigurer {
    private final AuditService audit;

    public AuditConfig(AuditService audit) { this.audit = audit; }

    @Override
    public void addInterceptors(InterceptorRegistry registry) { registry.addInterceptor(new AuditInterceptor(audit)); }
}
