package com.seisa.scc.persistence;

import com.seisa.scc.domain.Salesperson;

import java.util.Optional;

/**
 * Loads salespeople from storage.
 *
 * <p>This is Dependency Inversion: {@code PayoutService} depends on this
 * interface, not on JDBC or Supabase. {@link JdbcSalespersonRepository} is the
 * Postgres implementation, and tests use an in-memory one.
 */
public interface SalespersonRepository {
    /**
     * Finds one salesperson by id.
     *
     * @return the salesperson, or empty when that id does not exist
     */
    Optional<Salesperson> findById(String id);
}
