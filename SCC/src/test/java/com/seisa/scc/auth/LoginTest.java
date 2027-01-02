package com.seisa.scc.auth;

import com.seisa.scc.config.EnvFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks hashing, logging in, and creating an account. */
class LoginTest {
    private static final char[] PASSWORD = "correct horse battery".toCharArray();

    /** Uses few iterations, so the tests stay fast. */
    private final PasswordHasher hasher = new PasswordHasher(1_000);

    @Test
    void acceptsOnlyTheRightUsernameAndPassword() {
        LoginService logins =
                new LoginService(new Account("manager", hasher.hash(PASSWORD)), hasher);

        assertTrue(logins.isValid("manager", PASSWORD));
        assertFalse(logins.isValid("manager", "Correct horse battery".toCharArray()));
        assertFalse(logins.isValid("manager", new char[0]));
        assertFalse(logins.isValid("someone", PASSWORD));
        assertFalse(logins.isValid(null, PASSWORD));
    }

    @Test
    void saltsEveryHashAndNeverStoresThePassword() {
        String first = hasher.hash(PASSWORD);

        assertNotEquals(first, hasher.hash(PASSWORD));
        assertTrue(first.startsWith("pbkdf2-sha256:1000:"));
        assertFalse(first.contains("horse"));
    }

    /** The strength is read from the hash, so an app with a new default accepts old ones. */
    @Test
    void checksAHashMadeWithAnotherStrength() {
        assertTrue(new PasswordHasher().matches(PASSWORD, hasher.hash(PASSWORD)));
    }

    @Test
    void rejectsADamagedHash() {
        assertThrows(IllegalStateException.class, () -> hasher.matches(PASSWORD, "damaged"));
    }

    @Test
    void doesNotPrintTheHash() {
        assertEquals("Account[username=manager]", new Account("manager", "secret").toString());
    }

    /** Changing the password replaces the old account and leaves other settings alone. */
    @Test
    void savesAnAccountOverTheOldOne(@TempDir Path folder) throws Exception {
        Path path = folder.resolve(".env");
        Files.writeString(path, "# comment\nSUPABASE_DB_URL=jdbc:x?a=1&b=2\n"
                + "SCC_USERNAME=old\nSCC_PASSWORD_HASH=old\n");

        AccountSettings.save(new Account("new", "a:b=c"), new EnvFile(path));

        assertEquals("# comment\nSUPABASE_DB_URL=jdbc:x?a=1&b=2\n"
                + "SCC_USERNAME=new\nSCC_PASSWORD_HASH=a:b=c\n", Files.readString(path));
    }

    @Test
    void explainsAnAccountThatCannotBeCreated() {
        char[] tooShort = "short".toCharArray();

        assertNull(CreateAccount.problemWith("manager", PASSWORD, PASSWORD.clone()));
        assertEquals("A username is required.",
                CreateAccount.problemWith(" ", PASSWORD, PASSWORD));
        assertEquals("The password must have at least 12 characters.",
                CreateAccount.problemWith("manager", tooShort, tooShort));
        assertEquals("The passwords are not the same.",
                CreateAccount.problemWith("manager", PASSWORD, tooShort));
        assertEquals("A username is required.", CreateAccount.problemWith(null, null, null));
    }
}
