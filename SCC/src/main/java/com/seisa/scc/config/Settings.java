package com.seisa.scc.config;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Finds the app's settings.
 *
 * <p>An environment variable wins over the {@code .env} file, so a server or a test can
 * supply its own values without changing the file.
 */
public final class Settings {
    /** The file in the folder the app is started from, which is {@code SCC}. */
    public static final Path ENV_PATH = Path.of(".env");

    private Settings() {
    }

    /** Returns a setting, or empty when it is missing or blank in both places. */
    public static Optional<String> get(String name) {
        return Optional.ofNullable(System.getenv(name))
                .filter(value -> !value.isBlank())
                .or(() -> new EnvFile(ENV_PATH).get(name));
    }
}
