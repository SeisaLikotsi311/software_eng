package com.seisa.scc.persistence;

import com.seisa.scc.domain.Salesperson;

import java.util.List;

/**
 * Lists the salespeople a user can choose from.
 *
 * <p>This is separate from {@link SalespersonRepository} because of Interface
 * Segregation: {@code PayoutService} only looks up one person, and the web API's
 * dropdown only needs the list. Neither depends on a method it does not use.
 */
public interface SalespersonDirectory {
    /**
     * Returns every salesperson, ordered by name. The list is empty when there
     * are none.
     */
    List<Salesperson> findAll();
}
