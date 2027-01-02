package com.seisa.scc.persistence;

import com.seisa.scc.SampleData;
import com.seisa.scc.calculation.CommissionCalculator;
import com.seisa.scc.config.ConnectionFactory;
import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.Deal;
import com.seisa.scc.domain.MonthClosedException;
import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.domain.SavedStatement;
import com.seisa.scc.plan.CommissionPlanFactory;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the JDBC repositories against a temporary Postgres on this machine.
 *
 * <p>The database is created from the real {@code schema.sql} and {@code seed.sql},
 * so those scripts are tested too. Supabase is never contacted.
 */
class JdbcRepositoriesTest {
    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);

    private static EmbeddedPostgres postgres;
    private static JdbcSalespersonRepository salespeople;
    private static JdbcDealRepository deals;
    private static JdbcStatementRepository statements;

    @BeforeAll
    static void startDatabase() throws IOException, SQLException {
        postgres = EmbeddedPostgres.start();
        run(script("/db/schema.sql"));
        run(script("/db/seed.sql"));
        run(script("/db/seed.sql")); // A second run must be harmless.
        run("""
                insert into salespeople values ('sp-other', 'Other Person', 'FLAT', 10000.00);
                insert into deals values
                    ('other-dec', 'sp-other', 'Not Amina''s', 1.00, '2026-12-10', false),
                    ('nov-last', 'sp-amina', 'Day before', 2.00, '2026-11-30', false),
                    ('jan-first', 'sp-amina', 'Next month', 3.00, '2027-01-01', false),
                    ('jan-last', 'sp-amina', 'Last day', 4.00, '2027-01-31', false);
                """);

        ConnectionFactory connections = () -> postgres.getPostgresDatabase().getConnection();
        salespeople = new JdbcSalespersonRepository(connections);
        deals = new JdbcDealRepository(connections);
        statements = new JdbcStatementRepository(connections);
    }

    @AfterAll
    static void stopDatabase() throws IOException {
        if (postgres != null) {
            postgres.close();
        }
    }

    /** Each test starts without saved statements, so tests cannot affect each other. */
    @BeforeEach
    void clearStatements() throws SQLException {
        run("delete from commission_statements");
    }

    @Test
    void loadsAmina() {
        assertEquals(
                Optional.of(new Salesperson(
                        "sp-amina", "Amina Dlamini", "TIERED", new BigDecimal("50000.00"))),
                salespeople.findById("sp-amina"));
    }

    @Test
    void returnsEmptyForUnknownSalesperson() {
        assertEquals(Optional.empty(), salespeople.findById("nobody"));
    }

    @Test
    void listsEverySalespersonByName() {
        List<String> names = salespeople.findAll().stream().map(Salesperson::name).toList();

        assertEquals(List.of("Amina Dlamini", "Other Person"), names);
    }

    /** Also proves that other people's deals and neighbouring months are left out. */
    @Test
    void loadsOnlyAminasDecemberDealsInDateOrder() {
        assertEquals(
                List.of(
                        amina("deal-001", "CRM Licence", "25000.00", "2026-12-03", true),
                        amina("deal-002", "Support Contract", "18000.00", "2026-12-10", false),
                        amina("deal-003", "Analytics Add-on", "12000.00", "2026-12-17", false),
                        amina("deal-004", "Training Package", "7000.00", "2026-12-22", false)),
                deals.findBySalespersonAndMonth("sp-amina", DECEMBER));
    }

    @Test
    void includesFirstAndLastDayOfTheMonth() {
        List<String> ids = deals.findBySalespersonAndMonth("sp-amina", DECEMBER.plusMonths(1))
                .stream().map(Deal::id).toList();

        assertEquals(List.of("jan-first", "jan-last"), ids);
    }

    @Test
    void returnsNoDealsForAnEmptyMonth() {
        assertEquals(List.of(), deals.findBySalespersonAndMonth("sp-amina", YearMonth.of(2020, 1)));
    }

    /** Follows the whole path: load, choose the plan, calculate. */
    @Test
    void loadedDataProducesTheReadmeCommission() {
        Salesperson amina = salespeople.findById("sp-amina").orElseThrow();

        CommissionStatement statement = new CommissionCalculator().calculate(
                amina,
                DECEMBER,
                deals.findBySalespersonAndMonth(amina.id(), DECEMBER),
                new CommissionPlanFactory().create(amina.planCode()),
                List.of());

        assertEquals(new BigDecimal("62000.00"), statement.revenue());
        assertEquals(new BigDecimal("4840.00"), statement.baseCommission());
    }

    /** Uses a different value in every column, so a swapped column fails. */
    @Test
    void savesEveryColumnOfAStatement() throws SQLException {
        statements.save(sampleStatement("sp-amina"));

        try (Connection connection = postgres.getPostgresDatabase().getConnection();
             Statement query = connection.createStatement();
             ResultSet row = query.executeQuery("select * from commission_statements")) {
            assertTrue(row.next());
            assertEquals("sp-amina", row.getString("salesperson_id"));
            assertEquals("TIERED", row.getString("plan_code"));
            assertEquals(LocalDate.of(2026, 12, 1), row.getObject("month", LocalDate.class));
            assertEquals(4, row.getInt("deal_count"));
            assertEquals(new BigDecimal("62000.00"), row.getBigDecimal("revenue"));
            assertEquals(new BigDecimal("4840.00"), row.getBigDecimal("base_commission"));
            assertEquals(new BigDecimal("1500.00"), row.getBigDecimal("bonuses"));
            assertEquals(new BigDecimal("6340.00"), row.getBigDecimal("total_payout"));
        }
    }

    /** Saves for two people, and checks that reading gives back exactly what was saved. */
    @Test
    void readsTheLatestStatementsNewestFirst() {
        CommissionStatement oldest = sampleStatement("sp-amina");
        CommissionStatement middle = CommissionStatement.builder()
                .salesperson(salespeople.findById("sp-other").orElseThrow())
                .planCode("FLAT")
                .month(YearMonth.of(2027, 1))
                .dealCount(1)
                .revenue(new BigDecimal("100.00"))
                .baseCommission(new BigDecimal("5.00"))
                .bonuses(new BigDecimal("0.00"))
                .build();
        CommissionStatement newest = CommissionStatement.builder()
                .salesperson(SampleData.AMINA)
                .planCode("QUOTA")
                .month(YearMonth.of(2026, 11))
                .dealCount(0)
                .revenue(new BigDecimal("0.00"))
                .baseCommission(new BigDecimal("0.00"))
                .bonuses(new BigDecimal("0.00"))
                .build();
        statements.save(oldest);
        statements.save(middle);
        statements.save(newest);

        List<SavedStatement> latest = statements.findLatest(2);

        assertEquals(List.of(newest, middle),
                latest.stream().map(SavedStatement::statement).toList());
        assertTrue(latest.get(0).id() > latest.get(1).id());
        assertTrue(!latest.get(0).createdAt().isBefore(latest.get(1).createdAt()));
    }

    /** The database itself refuses the second statement, and keeps the first. */
    @Test
    void closesAMonthOnlyOncePerSalesperson() {
        assertFalse(statements.isClosed("sp-amina", DECEMBER));
        statements.save(sampleStatement("sp-amina"));

        MonthClosedException error = assertThrows(MonthClosedException.class,
                () -> statements.save(sampleStatement("sp-amina")));
        statements.save(sampleStatement("sp-other"));

        assertEquals("December 2026 is already closed for Amina Dlamini", error.getMessage());
        assertTrue(statements.isClosed("sp-amina", DECEMBER));
        assertFalse(statements.isClosed("sp-amina", DECEMBER.minusMonths(1)));
        assertEquals(2, statements.findLatest(10).size());
    }

    @Test
    void returnsAnEmptyHistory() {
        assertEquals(List.of(), statements.findLatest(10));
    }

    /** The table requires a known salesperson, so this insert is rejected. */
    @Test
    void reportsStatementsThatCannotBeSaved() {
        assertThrows(DataAccessException.class,
                () -> statements.save(sampleStatement("nobody")));
    }

    /** Uses its own person and month, and removes them, so other tests are not affected. */
    @Test
    void addsASalespersonAndADeal() throws SQLException {
        Salesperson ben =
                new Salesperson("sp-new", "Ben Nkosi", "FLAT", new BigDecimal("10000.00"));
        Deal deal = new Deal("deal-new", "sp-new", "CRM", new BigDecimal("2500.50"),
                LocalDate.of(2026, 10, 31), true);
        try {
            salespeople.add(ben);
            deals.add(deal);

            assertEquals(Optional.of(ben), salespeople.findById("sp-new"));
            assertEquals(List.of(deal),
                    deals.findBySalespersonAndMonth("sp-new", YearMonth.of(2026, 10)));
            assertThrows(DataAccessException.class, () -> salespeople.add(ben));
            assertThrows(DataAccessException.class, () -> deals.add(deal));
        } finally {
            run("delete from deals where id = 'deal-new'");
            run("delete from salespeople where id = 'sp-new'");
        }
    }

    @Test
    void wrapsSqlErrors() {
        ConnectionFactory broken = () -> {
            throw new SQLException("connection refused");
        };

        DataAccessException salespersonError = assertThrows(DataAccessException.class,
                () -> new JdbcSalespersonRepository(broken).findById("sp-amina"));
        DataAccessException dealError = assertThrows(DataAccessException.class,
                () -> new JdbcDealRepository(broken)
                        .findBySalespersonAndMonth("sp-amina", DECEMBER));

        assertInstanceOf(SQLException.class, salespersonError.getCause());
        assertInstanceOf(SQLException.class, dealError.getCause());
    }

    /** Creates the README's example statement for the given salesperson id. */
    private static CommissionStatement sampleStatement(String salespersonId) {
        return CommissionStatement.builder()
                .salesperson(new Salesperson(
                        salespersonId, "Amina Dlamini", "TIERED", new BigDecimal("50000.00")))
                .planCode("TIERED")
                .month(DECEMBER)
                .dealCount(4)
                .revenue(new BigDecimal("62000.00"))
                .baseCommission(new BigDecimal("4840.00"))
                .bonuses(new BigDecimal("1500.00"))
                .build();
    }

    /** Creates an expected deal owned by Amina. */
    private static Deal amina(
            String id, String product, String amount, String closeDate, boolean newLogo) {
        return new Deal(id, "sp-amina", product, new BigDecimal(amount),
                LocalDate.parse(closeDate), newLogo);
    }

    /** Reads a SQL script from the application's resources. */
    private static String script(String path) throws IOException {
        try (InputStream in = JdbcRepositoriesTest.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Runs one or more SQL statements against the temporary database. */
    private static void run(String sql) throws SQLException {
        try (Connection connection = postgres.getPostgresDatabase().getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
