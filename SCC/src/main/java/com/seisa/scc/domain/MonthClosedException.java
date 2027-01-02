package com.seisa.scc.domain;

import java.time.YearMonth;

/**
 * Reports that a month is already closed for a salesperson. Closing it again would
 * give it two final payouts, and a deal added to it would never be paid.
 */
public final class MonthClosedException extends RuntimeException {
    /**
     * @param month the closed month
     * @param salesperson how to refer to the person in the message, such as their name
     */
    public MonthClosedException(YearMonth month, String salesperson) {
        super(MonthText.of(month) + " is already closed for " + salesperson);
    }
}
