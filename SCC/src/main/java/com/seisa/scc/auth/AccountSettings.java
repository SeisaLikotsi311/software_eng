package com.seisa.scc.auth;

import com.seisa.scc.config.EnvFile;
import com.seisa.scc.config.Settings;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Loads the account from the settings, and stores a new one in {@code .env}. */
public final class AccountSettings {
    /** Setting that holds the username. */
    public static final String ENV_USERNAME = "SCC_USERNAME";
    /** Setting that holds the hashed password. */
    public static final String ENV_PASSWORD_HASH = "SCC_PASSWORD_HASH";

    /** What to tell the user when there is no account yet. */
    public static final String MISSING_MESSAGE = """
            There is no login yet. Create one with:
            mvn -q compile exec:java -Dexec.mainClass=com.seisa.scc.auth.CreateAccount""";

    private AccountSettings() {
    }

    /** Returns the account, or empty when either setting is missing. */
    public static Optional<Account> load() {
        return Settings.get(ENV_USERNAME).flatMap(username ->
                Settings.get(ENV_PASSWORD_HASH).map(hash -> new Account(username, hash)));
    }

    /** Stores the account in {@code file}, replacing an earlier one. */
    static void save(Account account, EnvFile file) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put(ENV_USERNAME, account.username());
        values.put(ENV_PASSWORD_HASH, account.passwordHash());
        file.set(values);
    }
}
