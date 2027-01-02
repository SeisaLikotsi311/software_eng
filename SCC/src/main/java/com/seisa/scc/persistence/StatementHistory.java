package com.seisa.scc.persistence;

import com.seisa.scc.domain.SavedStatement;

import java.util.List;

/**
 * Reads statements that were saved earlier.
 *
 * <p>This is separate from {@link StatementRepository} because of Interface
 * Segregation: {@code PayoutService} only saves statements, and the history screens
 * only read them.
 */
public interface StatementHistory {
    /** How many statements the web page and the terminal show. */
    int SCREEN_LIMIT = 50;

    /**
     * Returns the most recently saved statements for all salespeople, newest first.
     *
     * @param limit the most statements to return
     * @return the statements, or an empty list when none are saved
     */
    List<SavedStatement> findLatest(int limit);
}
