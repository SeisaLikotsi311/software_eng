package com.seisa.scc.persistence;

import com.seisa.scc.domain.Deal;

import java.time.YearMonth;
import java.util.List;

/**
 * Loads closed deals from storage.
 *
 * <p>Callers ask for one salesperson and one month. The repository decides how
 * that filter is written in SQL. Callers do not. {@link JdbcDealRepository} is the
 * Postgres implementation.
 */
public interface DealRepository {
    /**
     * Returns every deal that salesperson closed during {@code month}.
     * The list is empty when they closed nothing.
     */
    List<Deal> findBySalespersonAndMonth(String salespersonId, YearMonth month);
}
