package com.seisa.scc.persistence;

import com.seisa.scc.config.ConnectionFactory;
import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.MonthClosedException;
import com.seisa.scc.domain.SavedStatement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves and reads statements in the Postgres {@code commission_statements} table.
 *
 * <p>The table accepts one statement per salesperson and month. The database enforces
 * that itself, so it holds even when two people close a month at the same moment.
 */
public final class JdbcStatementRepository
        implements StatementRepository, StatementHistory, ClosedMonths {
    /** Postgres error code for a row that breaks a unique index. */
    private static final String UNIQUE_VIOLATION = "23505";

    private static final String INSERT = """
            insert into commission_statements
                (salesperson_id, plan_code, month, deal_count,
                 revenue, base_commission, bonuses, total_payout)
            values (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    /** The id settles the order of statements saved at the same moment. */
    private static final String FIND_LATEST = """
            select s.id, s.created_at, s.salesperson_id, p.name, s.plan_code, s.month,
                   s.deal_count, s.revenue, s.base_commission, s.bonuses, s.total_payout
            from commission_statements s
            join salespeople p on p.id = s.salesperson_id
            order by s.created_at desc, s.id desc
            limit ?
            """;

    private static final String IS_CLOSED = """
            select exists (
                select 1 from commission_statements where salesperson_id = ? and month = ?)
            """;

    private final ConnectionFactory connections;

    /**
     * @param connections opens the connection used by each call
     */
    public JdbcStatementRepository(ConnectionFactory connections) {
        this.connections = connections;
    }

    /**
     * {@inheritDoc}
     * The month is stored as its first day, because Postgres has no year-month type.
     *
     * @throws DataAccessException when the insert fails for another reason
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
            if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new MonthClosedException(
                        statement.month(), statement.salespersonName());
            }
            throw new DataAccessException(
                    "Could not save the statement for salesperson " + statement.salespersonId()
                            + " in " + statement.month(), e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws DataAccessException when the query fails
     */
    @Override
    public List<SavedStatement> findLatest(int limit) {
        try (Connection connection = connections.open();
             PreparedStatement query = connection.prepareStatement(FIND_LATEST)) {
            query.setInt(1, limit);
            try (ResultSet rows = query.executeQuery()) {
                List<SavedStatement> history = new ArrayList<>();
                while (rows.next()) {
                    history.add(toSavedStatement(rows));
                }
                return history;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load saved statements", e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws DataAccessException when the query fails
     */
    @Override
    public boolean isClosed(String salespersonId, YearMonth month) {
        try (Connection connection = connections.open();
             PreparedStatement query = connection.prepareStatement(IS_CLOSED)) {
            query.setString(1, salespersonId);
            query.setObject(2, month.atDay(1));
            try (ResultSet row = query.executeQuery()) {
                row.next();
                return row.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not check whether " + month + " is closed", e);
        }
    }

    /**
     * Converts the current row. The stored total is used as it is, so history shows
     * what was really paid even if the commission rules change later.
     */
    private static SavedStatement toSavedStatement(ResultSet row) throws SQLException {
        CommissionStatement statement = new CommissionStatement(
                row.getString("salesperson_id"),
                row.getString("name"),
                row.getString("plan_code"),
                YearMonth.from(row.getObject("month", LocalDate.class)),
                row.getInt("deal_count"),
                row.getBigDecimal("revenue"),
                row.getBigDecimal("base_commission"),
                row.getBigDecimal("bonuses"),
                row.getBigDecimal("total_payout"));
        return new SavedStatement(
                row.getLong("id"),
                row.getObject("created_at", OffsetDateTime.class).toInstant(),
                statement);
    }
}
