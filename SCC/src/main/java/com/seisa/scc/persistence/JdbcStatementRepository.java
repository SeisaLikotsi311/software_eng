package com.seisa.scc.persistence;

import com.seisa.scc.config.ConnectionFactory;
import com.seisa.scc.domain.CommissionStatement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Saves statements to the Postgres {@code commission_statements} table.
 *
 * <p>Every save adds a row, so calculating the same month twice keeps both
 * results. The {@code created_at} column shows which one is newer.
 */
public final class JdbcStatementRepository implements StatementRepository {
    private static final String INSERT = """
            insert into commission_statements
                (salesperson_id, plan_code, month, deal_count,
                 revenue, base_commission, bonuses, total_payout)
            values (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private final ConnectionFactory connections;

    /**
     * @param connections opens the connection used by each insert
     */
    public JdbcStatementRepository(ConnectionFactory connections) {
        this.connections = connections;
    }

    /**
     * {@inheritDoc}
     * The month is stored as its first day, because Postgres has no year-month type.
     *
     * @throws DataAccessException when the insert fails
     */
    @Override
    public void save(CommissionStatement statement) {
        try (Connection connection = connections.open();
             PreparedStatement insert = connection.prepareStatement(INSERT)) {
            insert.setString(1, statement.salespersonId());
            insert.setString(2, statement.planCode());
            insert.setObject(3, statement.month().atDay(1));
            insert.setInt(4, statement.dealCount());
            insert.setBigDecimal(5, statement.revenue());
            insert.setBigDecimal(6, statement.baseCommission());
            insert.setBigDecimal(7, statement.bonuses());
            insert.setBigDecimal(8, statement.totalPayout());
            insert.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not save the statement for salesperson " + statement.salespersonId()
                            + " in " + statement.month(), e);
        }
    }
}
