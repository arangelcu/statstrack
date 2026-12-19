package dev.statstrack.tenant;

import jakarta.persistence.*;

@Entity
@Table(name = "tenant")
public class Tenant {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true) private String code;
    @Column(nullable = false) private String name;
    @Column(name = "default_locale", nullable = false) private String defaultLocale = "es";
    @Column(nullable = false) private boolean active = true;

    protected Tenant() {}
    public Tenant(String code, String name, String defaultLocale) {
        this.code = code; this.name = name; this.defaultLocale = defaultLocale;
    }
    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDefaultLocale() { return defaultLocale; }
    public boolean isActive() { return active; }
}
