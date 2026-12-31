package com.seisa.scc.notify;

import com.seisa.scc.domain.CommissionStatement;

import java.io.PrintStream;

/**
 * Tells payroll how much to pay and to whom.
 *
 * <p>This version prints a line. Real payroll integration is out of scope.
 */
public final class PayrollNotifier implements Notifier {
    private final PrintStream out;

    /**
     * @param out where the message is printed
     */
    public PayrollNotifier(PrintStream out) {
        this.out = out;
    }

    /** Prints the salesperson's id, month, and total payout. */
    @Override
    public void notifyCalculated(CommissionStatement statement) {
        out.printf("[Payroll] Pay %s to %s (%s) for %s%n",
                statement.totalPayout().toPlainString(), statement.salespersonName(),
                statement.salespersonId(), statement.month());
    }
}
