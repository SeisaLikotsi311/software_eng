package com.seisa.scc.console;

import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.SavedStatement;

import java.io.PrintStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Prints saved statements as a table, one line each.
 *
 * <p>Like {@link StatementPrinter}, it only decides how the values look.
 */
public final class HistoryPrinter {
    private static final String ROW = "%-16s  %-20s  %-7s  %-8s  %12s  %12s  %12s%n";

    private final PrintStream out;
    private final DateTimeFormatter savedFormat;

    /**
     * @param out where the table is printed
     * @param zone time zone used to show when each statement was saved
     */
    public HistoryPrinter(PrintStream out, ZoneId zone) {
        this.out = out;
        this.savedFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zone);
    }

    /** Prints the statements in the order given, or a message when there are none. */
    public void print(List<SavedStatement> history) {
        if (history.isEmpty()) {
            out.println("No statements have been saved yet.");
            return;
        }
        out.printf(ROW, "Saved", "Salesperson", "Month", "Plan",
                "Base", "Bonuses", "Total payout");
        for (SavedStatement saved : history) {
            CommissionStatement statement = saved.statement();
            out.printf(ROW, savedFormat.format(saved.createdAt()), statement.salespersonName(),
                    statement.month(), statement.planCode(),
                    statement.baseCommission().toPlainString(),
                    statement.bonuses().toPlainString(),
                    statement.totalPayout().toPlainString());
        }
    }
}
