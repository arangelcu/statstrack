package dev.statstrack.tenant;

/** Holds the tenant code of the current request/thread. */
public final class TenantContext {
    public static final String NONE = "__none__";
    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(String tenant) { CURRENT.set(tenant); }
    public static String get() { return CURRENT.get(); }
    public static void clear() { CURRENT.remove(); }
}
