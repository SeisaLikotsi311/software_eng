package com.seisa.scc.config;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Opens database connections.
 *
 * <p>Repositories depend on this interface, not on where the database is. The app
 * passes {@link JdbcConnectionFactory}, which connects to Supabase. Tests pass a
 * factory for a temporary local database.
 */
@FunctionalInterface
public interface ConnectionFactory {
    /**
     * Opens a new connection. The caller closes it.
     *
     * @throws SQLException when the connection cannot be opened
     */
    Connection open() throws SQLException;
}
