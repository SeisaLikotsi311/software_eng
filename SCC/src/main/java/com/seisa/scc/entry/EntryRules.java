package com.seisa.scc.entry;

import java.math.BigDecimal;

/** Rules shared by everything a user can enter. */
final class EntryRules {
    /** The largest amount the database columns can hold: {@code numeric(12, 2)}. */
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");

    private EntryRules() {
    }

    /**
     * Checks that text was entered.
     *
     * @param label name of the value, used in the message
     * @return the text without spaces around it
     * @throws IllegalArgumentException when the text is missing or blank
     */
    static String requireText(String label, String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(label + " is required");
        }
        return text.strip();
    }

    /**
     * Checks that an amount is above zero, fits the database, and has at most two
     * decimals. Extra decimals are rejected, not rounded, so the stored amount is
     * always the one that was entered.
     *
     * @param label name of the value, used in the message
     * @return the amount with exactly two decimals
     * @throws IllegalArgumentException when the amount breaks a rule
     */
    static BigDecimal requireAmount(String label, BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException(label + " is required");
        }
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException(label + " must be more than zero");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException(
                    label + " must not be more than " + MAX_AMOUNT.toPlainString());
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(label + " must not have more than two decimals");
        }
        return amount.setScale(2);
    }
}
