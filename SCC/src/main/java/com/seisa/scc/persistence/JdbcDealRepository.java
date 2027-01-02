package com.seisa.scc.persistence;

import com.seisa.scc.config.ConnectionFactory;
import com.seisa.scc.domain.Deal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads and adds closed deals in the Postgres {@code deals} table.
 *
 * <p>Each call opens its own connection and closes it before returning.
 */
public final class JdbcDealRepository implements DealRepository, DealWriter {
    /**
     * The month is a range that includes its first day and excludes the first day
     * of the next month, so the length of the month does not matter.
     */
    private static final String FIND_BY_SALESPERSON_AND_MONTH = """
            select id, salesperson_id, product, amount, close_date, new_logo
            from deals
            where salesperson_id = ?
              and close_date >= ?
              and close_date < ?
            order by close_date, id
            """;

    private static final String INSERT = """
            insert into deals (id, salesperson_id, product, amount, close_date, new_logo)
            values (?, ?, ?, ?, ?, ?)
            """;

    private final ConnectionFactory connections;

    /**
     * @param connections opens the connection used by each query
     */
    public JdbcDealRepository(ConnectionFactory connections) {
        this.connections = connections;
    }

    /**
     * {@inheritDoc}
     * Deals are ordered by close date, then id.
     *
     * @throws DataAccessException when the query fails
     */
    @Override
    public List<Deal> findBySalespersonAndMonth(String salespersonId, YearMonth month) {
        try (Connection connection = connections.open();
             PreparedStatement query =
                     connection.prepareStatement(FIND_BY_SALESPERSON_AND_MONTH)) {
            query.setString(1, salespersonId);
            query.setObject(2, month.atDay(1));
            query.setObject(3, month.plusMonths(1).atDay(1));
            try (ResultSet rows = query.executeQuery()) {
                List<Deal> deals = new ArrayList<>();
                while (rows.next()) {
                    deals.add(toDeal(rows));
                }
                return deals;
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not load deals for salesperson " + salespersonId + " in " + month, e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws DataAccessException when the insert fails
     */
    @Override
    public void add(Deal deal) {
        try (Connection connection = connections.open();
             PreparedStatement insert = connection.prepareStatement(INSERT)) {
            insert.setString(1, deal.id());
            insert.setString(2, deal.salespersonId());
            insert.setString(3, deal.product());
            insert.setBigDecimal(4, deal.amount());
            insert.setObject(5, deal.closeDate());
            insert.setBoolean(6, deal.newLogo());
            insert.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not add deal " + deal.product(), e);
        }
    }

    /** Converts the current row to a {@link Deal}. */
    private static Deal toDeal(ResultSet row) throws SQLException {
        return new Deal(
                row.getString("id"),
                row.getString("salesperson_id"),
                row.getString("product"),
                row.getBigDecimal("amount"),
                row.getObject("close_date", LocalDate.class),
                row.getBoolean("new_logo"));
    }
}
