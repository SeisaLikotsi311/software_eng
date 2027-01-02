package com.seisa.scc.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks that {@link EnvFile} reads values exactly as written. */
class EnvFileTest {
    @TempDir
    private Path folder;

    /** Everything after the first equals sign belongs to the value. */
    @Test
    void readsValuesAndIgnoresCommentsAndBlanks() throws Exception {
        Path path = folder.resolve(".env");
        Files.writeString(path, "# URL=comment\nURL=jdbc:x?user=a&password=b%26\nEMPTY=\n");
        EnvFile file = new EnvFile(path);

        assertEquals(Optional.of("jdbc:x?user=a&password=b%26"), file.get("URL"));
        assertEquals(Optional.empty(), file.get("EMPTY"));
        assertEquals(Optional.empty(), file.get("UR"));
    }

    @Test
    void hasNoValuesWithoutAFile() {
        assertEquals(Optional.empty(), new EnvFile(folder.resolve("missing")).get("URL"));
    }
}
