package com.seisa.scc.auth;

import com.seisa.scc.config.EnvFile;
import com.seisa.scc.config.Settings;

import java.io.Console;
import java.util.Arrays;

/**
 * Creates the login, or replaces it when the password must change.
 *
 * <p>This is a small program of its own. It hides the password while it is typed and
 * stores only the hash in {@code .env}.
 */
public final class CreateAccount {
    private static final int MIN_PASSWORD_LENGTH = 12;

    private CreateAccount() {
    }

    /** Asks for a username and password, then stores the account. */
    public static void main(String[] args) {
        Console console = System.console();
        if (console == null || !console.isTerminal()) {
            System.out.println("Run this in a terminal window, so the password can be hidden.");
            return;
        }
        String username = console.readLine("Username: ");
        char[] password = console.readPassword(
                "Password (at least %d characters, hidden while you type): ",
                MIN_PASSWORD_LENGTH);
        char[] repeated = console.readPassword("Password again: ");

        String problem = problemWith(username, password, repeated);
        if (problem != null) {
            System.out.println(problem + " Nothing was saved.");
            return;
        }
        AccountSettings.save(
                new Account(username.strip(), new PasswordHasher().hash(password)),
                new EnvFile(Settings.ENV_PATH));
        System.out.println("Saved the login for " + username.strip() + " in .env.");
    }

    /**
     * Checks the answers. They are {@code null} when the input ended early.
     *
     * @return what is wrong, or {@code null} when the account can be saved
     */
    static String problemWith(String username, char[] password, char[] repeated) {
        if (username == null || username.isBlank()) {
            return "A username is required.";
        }
        if (password == null || password.length < MIN_PASSWORD_LENGTH) {
            return "The password must have at least " + MIN_PASSWORD_LENGTH + " characters.";
        }
        if (!Arrays.equals(password, repeated)) {
            return "The passwords are not the same.";
        }
        return null;
    }
}
