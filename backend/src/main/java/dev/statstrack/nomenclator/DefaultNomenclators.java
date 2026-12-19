package dev.statstrack.nomenclator;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

/** Nomenclators every tenant starts with. Plain SQL so it also works while another tenant's session is active. */
public final class DefaultNomenclators {
    private DefaultNomenclators() {}

    public record Unit(String code, String name) {}

    /** Units of measure used by the indicator rows of a model. */
    public static final List<Unit> UNITS = List.of(
        new Unit("L", "Litro / Liter"),
        new Unit("mL", "Mililitro / Milliliter"),
        new Unit("kg", "Kilogramo / Kilogram"),
        new Unit("g", "Gramo / Gram"),
        new Unit("t", "Tonelada / Tonne"),
        new Unit("u", "Unidad / Unit"),
        new Unit("heads", "Cabezas / Heads"),
        new Unit("USD", "Dólar / US dollar"),
        new Unit("USD/L", "Dólar por litro / USD per liter"),
        new Unit("USD/kg", "Dólar por kilogramo / USD per kilogram"),
        new Unit("%", "Porcentaje / Percent"),
        new Unit("m", "Metro / Meter"),
        new Unit("km", "Kilómetro / Kilometer"),
        new Unit("m2", "Metro cuadrado / Square meter"),
        new Unit("ha", "Hectárea / Hectare"),
        new Unit("h", "Hora / Hour"),
        new Unit("day", "Día / Day")
    );

    /** Idempotent: does nothing when the tenant already has a {@code UNITS} nomenclator. */
    public static void ensureFor(JdbcTemplate jdbc, String tenantCode) {
        Integer have = jdbc.queryForObject("select count(*) from nomenclator where tenant_id = ? and code = 'UNITS'", Integer.class, tenantCode);
        if (have != null && have > 0) return;
        jdbc.update("insert into nomenclator (tenant_id, code, name, structure) values (?, 'UNITS', 'Units of measure / Unidades de medida', 'LINEAR')", tenantCode);
        Long id = jdbc.queryForObject("select id from nomenclator where tenant_id = ? and code = 'UNITS'", Long.class, tenantCode);
        int order = 0;
        for (Unit u : UNITS) {
            jdbc.update("insert into nomenclator_item (tenant_id, nomenclator_id, parent_id, code, name, sort_order, path, active) values (?, ?, null, ?, ?, ?, '/', true)",
                tenantCode, id, u.code(), u.name(), order++);
        }
    }
}
