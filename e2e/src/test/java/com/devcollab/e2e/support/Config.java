package com.devcollab.e2e.support;

public final class Config {

    public static final String BASE_URL = get("E2E_BASE_URL", "http://localhost:3000");
    public static final Device DEVICE = Device.fromName(get("E2E_DEVICE", ""));
    // A phone profile runs in the engine that phone actually uses.
    public static final String BROWSER = DEVICE != null ? DEVICE.browser : get("E2E_BROWSER", "chromium");
    public static final boolean HEADLESS = Boolean.parseBoolean(get("E2E_HEADLESS", "true"));

    public static final String DB_URL = "jdbc:postgresql://"
            + get("E2E_DB_HOST", "localhost") + ":"
            + get("E2E_DB_PORT", "55432") + "/"
            + get("E2E_DB_NAME", "devcollab");
    public static final String DB_USER = get("E2E_DB_USER", "devcollab");
    public static final String DB_PASSWORD = get("E2E_DB_PASSWORD", "devcollab123");

    private Config() {
    }

    // A -D system property wins over an environment variable of the same name.
    private static String get(String key, String fallback) {
        String value = System.getProperty(key, System.getenv(key));
        return value == null || value.isBlank() ? fallback : value;
    }
}
