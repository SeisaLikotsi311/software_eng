package com.seisa.scc.persistence;

import java.time.YearMonth;

/**
 * Tells whether a month is closed. A month is closed once its statement is saved.
 *
 * <p>Another small interface (Interface Segregation): checking a new deal needs this one
 * answer, not the statements themselves.
 */
public interface ClosedMonths {
    /** Returns whether {@code month} is closed for that salesperson. */
    boolean isClosed(String salespersonId, YearMonth month);
}
