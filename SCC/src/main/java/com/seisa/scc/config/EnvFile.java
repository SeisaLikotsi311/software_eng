package com.seisa.scc.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reads and updates a {@code .env} file, which holds one {@code NAME=value} per line.
 *
 * <p>Values are used exactly as written. A shell would treat characters such as
 * {@code &} in the database URL as commands, which is why the app reads the file itself.
 */
public final class EnvFile {
    private final Path path;

    /**
     * @param path location of the file; it does not have to exist
     */
    public EnvFile(Path path) {
        this.path = path;
    }

    /** Returns the value of {@code name}, or empty when it is missing or blank. */
    public Optional<String> get(String name) {
        return lines().stream()
                .filter(line -> line.startsWith(name + "="))
                .map(line -> line.substring(name.length() + 1).strip())
                .filter(value -> !value.isEmpty())
                .findFirst();
    }

    /**
     * Sets values, replacing earlier ones with the same name. Every other line,
     * comments included, stays as it is.
     *
     * @param values values by name, added in this order
     */
    public void set(Map<String, String> values) {
        List<String> updated = new ArrayList<>(lines());
        values.forEach((name, value) -> {
            updated.removeIf(line -> line.startsWith(name + "="));
            updated.add(name + "=" + value);
        });
        try {
            Files.write(path, updated);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not update " + path, e);
        }
    }

    /** Returns every line, or none when there is no file. */
    private List<String> lines() {
        if (!Files.exists(path)) {
            return List.of();
        }
        try {
            return Files.readAllLines(path);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + path, e);
        }
    }
}
