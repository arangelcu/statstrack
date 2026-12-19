package dev.statstrack.tenant;

import java.util.Map;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.stereotype.Component;

/** Plugs the current tenant into Hibernate's @TenantId filtering. */
@Component
public class TenantResolver implements CurrentTenantIdentifierResolver<String>, HibernatePropertiesCustomizer {

    @Override
    public String resolveCurrentTenantIdentifier() {
        String t = TenantContext.get();
        return t == null ? TenantContext.NONE : t;
    }

    @Override
    public boolean validateExistingCurrentSessions() { return false; }

    @Override
    public void customize(Map<String, Object> props) {
        props.put("hibernate.tenant_identifier_resolver", this);
    }
}
