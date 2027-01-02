package com.seisa.scc.auth;

/**
 * Decides whether a username and password are right.
 *
 * <p>The terminal and the API both use this class, so there is one login and one rule.
 */
public final class LoginService {
    private final Account account;
    private final PasswordHasher hasher;

    /**
     * @param account the account that may log in
     * @param hasher checks the password
     */
    public LoginService(Account account, PasswordHasher hasher) {
        this.account = account;
        this.hasher = hasher;
    }

    /**
     * Returns whether both values are right. The password is checked even when the
     * username is wrong, so the response time does not reveal which one it was.
     */
    public boolean isValid(String username, char[] password) {
        boolean passwordMatches = hasher.matches(password, account.passwordHash());
        return account.username().equals(username) && passwordMatches;
    }
}
