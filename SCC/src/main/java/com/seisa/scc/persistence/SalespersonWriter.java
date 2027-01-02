package com.seisa.scc.persistence;

import com.seisa.scc.domain.Salesperson;

/**
 * Stores new salespeople.
 *
 * <p>Separate from the interfaces that read them (Interface Segregation), because
 * only the code that adds people needs it.
 */
public interface SalespersonWriter {
    /** Inserts one salesperson. Their id must not exist yet. */
    void add(Salesperson salesperson);
}
