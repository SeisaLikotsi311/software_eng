package com.seisa.scc.persistence;

import com.seisa.scc.domain.CommissionStatement;

/**
 * Saves a finished payout.
 *
 * <p>Saving is separate from calculating. The calculator builds a
 * {@link CommissionStatement}, then this repository stores it.
 * {@link JdbcStatementRepository} is the Postgres implementation.
 *
 * <p>Loading and saving are split across three small repository interfaces
 * (Interface Segregation), so a class only implements the methods it needs.
 */
public interface StatementRepository {
    /**
     * Inserts one calculated statement.
     */
    void save(CommissionStatement statement);
}
