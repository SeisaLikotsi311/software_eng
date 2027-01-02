package com.seisa.scc.api;

import java.time.YearMonth;
import java.util.List;

/**
 * The JSON body for previewing a statement and for closing a month.
 *
 * @param salespersonId who to pay; required
 * @param month month to calculate, written as {@code 2026-12}; required
 * @param planCode plan to use, or {@code null} for the salesperson's own plan
 * @param bonuses codes of the bonuses to apply; leaving it out means none
 */
record StatementRequest(
        String salespersonId, YearMonth month, String planCode, List<String> bonuses) {
    /**
     * Checks the required values and replaces missing bonuses with an empty list.
     *
     * @return a request that is safe to use
     * @throws IllegalArgumentException when a required value is missing
     */
    StatementRequest validated() {
        if (salespersonId == null || salespersonId.isBlank()) {
            throw new IllegalArgumentException("salespersonId is required");
        }
        if (month == null) {
            throw new IllegalArgumentException("month is required, for example 2026-12");
        }
        return new StatementRequest(
                salespersonId, month, planCode, bonuses == null ? List.of() : bonuses);
    }
}
