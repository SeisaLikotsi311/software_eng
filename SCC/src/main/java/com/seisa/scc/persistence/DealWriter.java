package com.seisa.scc.persistence;

import com.seisa.scc.domain.Deal;

/**
 * Stores new deals.
 *
 * <p>Separate from {@link DealRepository} (Interface Segregation), because the
 * payout calculation only reads deals.
 */
public interface DealWriter {
    /** Inserts one deal. Its id must not exist yet, and its salesperson must. */
    void add(Deal deal);
}
