package com.seisa.scc.auth;

/**
 * The manager account that can use the app.
 *
 * @param username name typed at login
 * @param passwordHash result of {@link PasswordHasher#hash}; never the password itself
 */
public record Account(String username, String passwordHash) {
    /** Leaves out the hash, so it cannot end up in a log by accident. */
    @Override
    public String toString() {
        return "Account[username=" + username + "]";
    }
}
