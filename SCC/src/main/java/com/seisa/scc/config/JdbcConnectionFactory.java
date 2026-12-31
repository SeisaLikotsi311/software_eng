package com.seisa.scc.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Opens a JDBC connection to Supabase Postgres.
 *
 * <p>Repositories use this when they need to query or insert. The URL comes
 * from {@link DatabaseSettings}, including {@code sslmode=require}.
 */
public final class JdbcConnectionFactory implements ConnectionFactory {
    /**
     * Opens a new connection. The caller closes it.
     *
     * @throws SQLException when the database rejects the connection
     * @throws IllegalStateException when the database URL is not configured
     */
    @Override
    public Connection open() throws SQLException {
        return DriverManager.getConnection(DatabaseSettings.url());
    }
}
