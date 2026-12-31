package com.seisa.scc.persistence;

import com.seisa.scc.domain.Salesperson;

import java.util.Optional;

/**
 * Loads salespeople from storage.
 *
 * <p>The calculator depends on this interface, not on JDBC or Supabase. The
 * Postgres implementation will live in its own class.
 */
public interface SalespersonRepository {
    /**
     * Finds one salesperson by id.
     *
     * @return the salesperson, or empty when that id does not exist
     */
    Optional<Salesperson> findById(String id);
}
