package com.seisa.scc.console;

import com.seisa.scc.domain.CommissionStatement;

import java.io.PrintStream;
import java.math.BigDecimal;

/**
 * Prints a {@link CommissionStatement} as aligned text.
 *
 * <p>This class only decides how a statement looks. Every number comes from the
 * statement, so changing the layout cannot change a payout (Single
 * Responsibility).
 */
public final class StatementPrinter {
    private final PrintStream out;

    /**
     * @param out where statements are printed, such as {@code System.out}
     */
    public StatementPrinter(PrintStream out) {
        this.out = out;
    }

    /**
     * Prints one statement, ending with base, bonuses, and total so the reader can
     * see how the payout was reached.
     */
    public void print(CommissionStatement statement) {
        line("Salesperson", statement.salespersonName());
        line("Plan", statement.planCode());
        line("Month", statement.month());
        line("Deals", statement.dealCount());
        line("Revenue", money(statement.revenue()));
        line("Base", money(statement.baseCommission()));
        line("Bonuses", money(statement.bonuses()));
        line("Total payout", money(statement.totalPayout()));
    }

    /** Prints one label and value, padded so the colons line up. */
    private void line(String label, Object value) {
        out.printf("%-12s: %s%n", label, value);
    }

    /** Writes an amount in full, never in scientific notation. */
    private static String money(BigDecimal amount) {
        return amount.toPlainString();
    }
}
