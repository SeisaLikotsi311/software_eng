package com.seisa.scc.domain;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Reports that a month is already closed for a salesperson. Closing it again would tell
 * payroll to pay twice, and a deal added to it would never be paid.
 */
public final class MonthClosedException extends RuntimeException {
    private static final DateTimeFormatter MONTH =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    /**
     * @param month the closed month
     * @param salesperson how to refer to the person in the message, such as their name
     */
    public MonthClosedException(YearMonth month, String salesperson) {
        super(MONTH.format(month) + " is already closed for " + salesperson);
    }
}
