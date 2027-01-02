package com.seisa.scc.persistence;

import com.seisa.scc.config.ConnectionFactory;
import com.seisa.scc.domain.Salesperson;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Loads and adds salespeople in the Postgres {@code salespeople} table.
 *
 * <p>It implements three small interfaces, so each caller only sees the method it
 * needs. Each call opens its own connection and closes it before returning.
 */
public final class JdbcSalespersonRepository
        implements SalespersonRepository, SalespersonDirectory, SalespersonWriter {
    private static final String FIND_BY_ID = """
            select id, name, plan_code, monthly_quota
            from salespeople
            where id = ?
            """;

    private static final String FIND_ALL = """
            select id, name, plan_code, monthly_quota
            from salespeople
            order by name, id
            """;

    private static final String INSERT = """
            insert into salespeople (id, name, plan_code, monthly_quota)
            values (?, ?, ?, ?)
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

    /**
     * {@inheritDoc}
     *
     * @throws DataAccessException when the query fails
     */
    @Override
    public List<Salesperson> findAll() {
        try (Connection connection = connections.open();
             PreparedStatement query = connection.prepareStatement(FIND_ALL);
             ResultSet rows = query.executeQuery()) {
            List<Salesperson> salespeople = new ArrayList<>();
            while (rows.next()) {
                salespeople.add(toSalesperson(rows));
            }
            return salespeople;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load salespeople", e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws DataAccessException when the insert fails
     */
    @Override
    public void add(Salesperson salesperson) {
        try (Connection connection = connections.open();
             PreparedStatement insert = connection.prepareStatement(INSERT)) {
            insert.setString(1, salesperson.id());
            insert.setString(2, salesperson.name());
            insert.setString(3, salesperson.planCode());
            insert.setBigDecimal(4, salesperson.monthlyQuota());
            insert.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not add salesperson " + salesperson.name(), e);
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
