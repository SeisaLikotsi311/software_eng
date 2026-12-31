package com.seisa.scc.persistence;

import com.seisa.scc.config.ConnectionFactory;
import com.seisa.scc.domain.Salesperson;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Loads salespeople from the Postgres {@code salespeople} table.
 *
 * <p>Each call opens its own connection and closes it before returning.
 */
public final class JdbcSalespersonRepository implements SalespersonRepository {
    private static final String FIND_BY_ID = """
            select id, name, plan_code, monthly_quota
            from salespeople
            where id = ?
            """;

    private final ConnectionFactory connections;

    /**
     * @param connections opens the connection used by each query
     */
    public JdbcSalespersonRepository(ConnectionFactory connections) {
        this.connections = connections;
    }

    /**
     * {@inheritDoc}
     *
     * @throws DataAccessException when the query fails
     */
    @Override
    public Optional<Salesperson> findById(String id) {
        try (Connection connection = connections.open();
             PreparedStatement query = connection.prepareStatement(FIND_BY_ID)) {
            query.setString(1, id);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? Optional.of(toSalesperson(row)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load salesperson " + id, e);
        }
    }

    /** Converts the current row to a {@link Salesperson}. */
    private static Salesperson toSalesperson(ResultSet row) throws SQLException {
        return new Salesperson(
                row.getString("id"),
                row.getString("name"),
                row.getString("plan_code"),
                row.getBigDecimal("monthly_quota"));
    }
}
