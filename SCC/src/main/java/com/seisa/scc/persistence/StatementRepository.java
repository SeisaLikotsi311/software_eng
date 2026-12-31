package com.seisa.scc.persistence;

import com.seisa.scc.domain.CommissionStatement;

/**
 * Saves a finished payout.
 *
 * <p>Saving is separate from calculating. The calculator builds a
 * {@link CommissionStatement}, then this repository stores it.
 */
public interface StatementRepository {
    /**
     * Inserts one calculated statement.
     */
    void save(CommissionStatement statement);
}
