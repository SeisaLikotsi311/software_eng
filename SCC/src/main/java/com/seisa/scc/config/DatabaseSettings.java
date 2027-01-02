package com.seisa.scc.config;

/** Supplies the location of the database, from {@link Settings}. */
public final class DatabaseSettings {
    /** Setting that holds the Supabase session-pooler JDBC URL. */
    public static final String ENV_URL = "SUPABASE_DB_URL";

    private DatabaseSettings() {
    }

    /** Returns whether {@link #ENV_URL} has a value. */
    public static boolean isConfigured() {
        return Settings.get(ENV_URL).isPresent();
    }

    /**
     * Returns the JDBC URL.
     *
     * @throws IllegalStateException when {@link #ENV_URL} is missing or blank
     */
    public static String url() {
        return Settings.get(ENV_URL).orElseThrow(() -> new IllegalStateException(
                "Set " + ENV_URL + " to the Supabase session pooler JDBC URL."));
    }
}
