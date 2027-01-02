package com.seisa.scc.notify;

import com.seisa.scc.domain.CommissionStatement;

import java.io.PrintStream;

/**
 * Shows the message payroll would receive: how much to pay and to whom.
 *
 * <p>Nothing is sent and nobody is paid. It only prints a line, marked as simulated.
 * To connect a real payroll system, write another {@link Notifier} and subscribe it instead.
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
        out.printf("[Payroll, simulated] Pay %s to %s (%s) for %s%n",
                statement.totalPayout().toPlainString(), statement.salespersonName(),
                statement.salespersonId(), statement.month());
    }
}
