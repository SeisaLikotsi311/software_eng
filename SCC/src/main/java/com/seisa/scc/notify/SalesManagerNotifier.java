package com.seisa.scc.notify;

import com.seisa.scc.domain.CommissionStatement;

import java.io.PrintStream;

/**
 * Tells the sales manager how much a salesperson sold.
 *
 * <p>This version prints a line. Real email integration is out of scope.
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
        out.printf("[Sales manager] %s closed %d deals worth %s in %s%n",
                statement.salespersonName(), statement.dealCount(),
                statement.revenue().toPlainString(), statement.month());
    }
}
