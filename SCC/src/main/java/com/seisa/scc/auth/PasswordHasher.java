package com.seisa.scc.auth;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Turns a password into a hash that can be stored, and checks a password against one.
 *
 * <p>A hash cannot be turned back into the password. It is made with PBKDF2, which comes
 * with Java and is slow on purpose, so guessing many passwords takes a long time. Each
 * hash uses its own random salt, so equal passwords give different hashes.
 *
 * <p>The stored text is {@code pbkdf2-sha256:iterations:salt:hash}. Keeping the number of
 * iterations with the hash means it can be raised later without breaking old hashes.
 */
public final class PasswordHasher {
    private static final String SCHEME = "pbkdf2-sha256";
    private static final int DEFAULT_ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;

    private final int iterations;

    /** Creates a hasher with the strength used for real accounts. */
    public PasswordHasher() {
        this(DEFAULT_ITERATIONS);
    }

    /**
     * @param iterations how much work each new hash takes; tests use a low number to
     *                   stay fast
     */
    public PasswordHasher(int iterations) {
        this.iterations = iterations;
    }

    /** Hashes a password with a new random salt. */
    public String hash(char[] password) {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        Base64.Encoder encoder = Base64.getEncoder().withoutPadding();
        return String.join(":", SCHEME, String.valueOf(iterations),
                encoder.encodeToString(salt),
                encoder.encodeToString(derive(password, salt, iterations)));
    }

    /**
     * Returns whether {@code password} produces {@code stored}. The comparison takes the
     * same time wherever the first difference is, so timing gives nothing away.
     *
     * @throws IllegalStateException when {@code stored} was not made by {@link #hash}
     */
    public boolean matches(char[] password, String stored) {
        String[] parts = stored.split(":");
        if (parts.length != 4 || !parts[0].equals(SCHEME)) {
            throw new IllegalStateException("The stored password hash is not valid. "
                    + "Create the login again.");
        }
        byte[] salt = Base64.getDecoder().decode(parts[2]);
        byte[] expected = Base64.getDecoder().decode(parts[3]);
        return MessageDigest.isEqual(
                expected, derive(password, salt, Integer.parseInt(parts[1])));
    }

    /** Runs PBKDF2 and clears its copy of the password afterwards. */
    private static byte[] derive(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("This Java version has no PBKDF2 support", e);
        } finally {
            spec.clearPassword();
        }
    }
}
