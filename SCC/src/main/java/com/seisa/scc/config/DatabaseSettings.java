package com.seisa.scc.config;

/**
 * Reads the database location from the process environment.
 *
 */
public final class DatabaseSettings {
    /** Environment variable that holds the Supabase session-pooler JDBC URL. */
    public static final String ENV_URL = "SUPABASE_DB_URL";

    private DatabaseSettings() {
    }

    /**
     * Returns whether {@link #ENV_URL} is set to a non-blank value.
     */
    public static boolean isConfigured() {
        String url = System.getenv(ENV_URL);
        return url != null && !url.isBlank();
    }

    /**
     * Returns the JDBC URL.
     *
     * @throws IllegalStateException when {@link #ENV_URL} is missing or blank
     */
    public static String url() {
        String url = System.getenv(ENV_URL);
        if (url == null || url.isBlank()) {
            throw new IllegalStateException(
                    "Set " + ENV_URL + " to the Supabase session pooler JDBC URL.");
        }
        return url;
    }
}
