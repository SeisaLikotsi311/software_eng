package com.seisa.scc.notify;

import com.seisa.scc.domain.CommissionStatement;

import java.io.PrintStream;

/**
 * Shows the message the sales manager would receive: how much a salesperson sold.
 *
 * <p>Nothing is sent. It only prints a line, marked as simulated.
 */
public final class SalesManagerNotifier implements Notifier {
    private final PrintStream out;

    /**
     * @param out where the message is printed
     */
    public SalesManagerNotifier(PrintStream out) {
        this.out = out;
    }

    /** Prints the number of deals, revenue, and month. */
    @Override
    public void notifyCalculated(CommissionStatement statement) {
        out.printf("[Sales manager, simulated] %s closed %d deals worth %s in %s%n",
                statement.salespersonName(), statement.dealCount(),
                statement.revenue().toPlainString(), statement.month());
    }
}
