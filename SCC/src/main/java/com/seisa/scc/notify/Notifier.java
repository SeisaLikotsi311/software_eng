package com.seisa.scc.notify;

import com.seisa.scc.domain.CommissionStatement;

/**
 *
 * <p>Payroll and the sales manager are separate notifiers. After a statement
 * is calculated, the app tells every registered notifier. A notifier prints
 * or records the event. It does not change the payout.
 */
public interface Notifier {
    /**
     * Receives a statement that has already been calculated.
     */
    void notifyCalculated(CommissionStatement statement);
}
