package com.seisa.scc.domain;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Writes months the way messages show them. */
public final class MonthText {
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private MonthText() {
    }

    /** Returns a month as text, such as {@code December 2026}. */
    public static String of(YearMonth month) {
        return FORMAT.format(month);
    }
}
