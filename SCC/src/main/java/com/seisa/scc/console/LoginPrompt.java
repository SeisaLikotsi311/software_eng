package com.seisa.scc.console;

import com.seisa.scc.auth.LoginService;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.function.Function;

/** Asks for the username and password before the terminal menu opens. */
public final class LoginPrompt {
    private static final int MAX_ATTEMPTS = 3;

    private final ConsoleInput input;
    private final PrintStream out;
    private final LoginService logins;
    private final Function<String, char[]> passwordReader;

    /**
     * @param input reads the username
     * @param out where messages are printed
     * @param logins checks the answers
     * @param passwordReader shows a prompt and reads the password, hidden if possible;
     *                       returns {@code null} when the input has ended
     */
    public LoginPrompt(
            ConsoleInput input,
            PrintStream out,
            LoginService logins,
            Function<String, char[]> passwordReader) {
        this.input = input;
        this.out = out;
        this.logins = logins;
        this.passwordReader = passwordReader;
    }

    /**
     * Asks until the login is right, at most three times.
     *
     * @return whether the user may continue
     */
    public boolean logIn() {
        try {
            for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
                if (attemptSucceeds()) {
                    return true;
                }
                out.println("Wrong username or password.");
            }
        } catch (InputEndedException e) {
            out.println();
        }
        return false;
    }

    /** Asks once, and clears the password from memory after checking it. */
    private boolean attemptSucceeds() {
        String username = input.ask("Username: ");
        char[] password = passwordReader.apply("Password: ");
        if (password == null) {
            throw new InputEndedException();
        }
        boolean valid = logins.isValid(username, password);
        Arrays.fill(password, ' ');
        return valid;
    }
}
