package com.seisa.scc.console;

import com.seisa.scc.SampleData;
import com.seisa.scc.calculation.CommissionCalculator;
import com.seisa.scc.calculation.PayoutService;
import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.Deal;
import com.seisa.scc.domain.SavedStatement;
import com.seisa.scc.notify.StatementPublisher;
import com.seisa.scc.persistence.DataAccessException;
import com.seisa.scc.persistence.StatementHistory;
import com.seisa.scc.persistence.StatementRepository;
import com.seisa.scc.plan.CommissionPlanFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Types choices into {@link ConsoleMenu} and checks the statements that result.
 * It uses the real {@link PayoutService} with in-memory repositories.
 */
class ConsoleMenuTest {
    private static final YearMonth MONTH = YearMonth.of(2026, 12);

    private final List<CommissionStatement> saved = new ArrayList<>();
    private final List<CommissionStatement> published = new ArrayList<>();
    /** What the menu reads for option 6. Tests replace it when they need history. */
    private StatementHistory history = limit -> List.of();

    /** Each slash in {@code keys} stands for pressing Enter. */
    @ParameterizedTest(name = "{0} pays {1} + {2} on {3}")
    @CsvSource({
            "1/7,           4840.00, 1500.00, TIERED",
            "5/7,           4840.00, 0.00,    TIERED",
            "2/flat/5/7,    3100.00, 0.00,    FLAT",
            "2/TIERED/5/7,  4840.00, 0.00,    TIERED",
            "2/quota/5/7,   6200.00, 0.00,    QUOTA",
            "3/5/7,         4840.00, 500.00,  TIERED",
            "4/5/7,         4840.00, 1000.00, TIERED",
            "3/4/5/7,       4840.00, 1500.00, TIERED",
            "3/4/3/5/7,     4840.00, 1000.00, TIERED",
            "2/flat/3/1/7,  4840.00, 1500.00, TIERED"
    })
    void calculatesWithTheChosenSettings(
            String keys, BigDecimal base, BigDecimal bonuses, String planCode) {
        type(keys, saved::add);

        assertEquals(1, saved.size());
        assertEquals(planCode, saved.getFirst().planCode());
        assertEquals(base, saved.getFirst().baseCommission());
        assertEquals(bonuses, saved.getFirst().bonuses());
        assertEquals(saved, published);
    }

    @Test
    void keepsTheCurrentPlanWhenTheCodeIsUnknown() {
        String output = type("2/flat/2/gold/5/7", saved::add);

        assertTrue(output.contains("Unknown commission plan code: GOLD"));
        assertEquals("FLAT", saved.getFirst().planCode());
    }

    @Test
    void explainsInvalidChoicesAndContinues() {
        String output = type("9//7", saved::add);

        assertEquals(2, output.lines()
                .filter(line -> line.contains("Enter a number from 1 to 7.")).count());
        assertTrue(output.contains("Goodbye."));
    }

    /** Input can end without option 7, for example when the user presses Ctrl+D. */
    @ParameterizedTest
    @CsvSource({"3", "2"})
    void exitsWhenInputEnds(String keys) {
        assertTrue(type(keys, saved::add).contains("Goodbye."));
    }

    /** A failed save must not be announced, and must not reveal the database error. */
    @Test
    void survivesAFailedSaveWithoutPublishing() {
        String output = type("5/7", statement -> {
            throw new DataAccessException("Could not save", new RuntimeException("secret-url"));
        });

        assertTrue(output.contains("Could not save"));
        assertTrue(output.contains("Goodbye."));
        assertFalse(output.contains("secret-url"));
        assertEquals(List.of(), published);
    }

    @Test
    void showsSavedStatements() {
        history = limit -> List.of(new SavedStatement(
                1, Instant.parse("2027-01-02T10:15:00Z"), SampleData.statement()));

        String output = type("6/7", saved::add);

        assertTrue(output.contains("Total payout"));
        assertTrue(output.contains("6340.00"));
        assertEquals(List.of(), saved);
    }

    @Test
    void survivesAHistoryThatCannotBeLoaded() {
        history = limit -> {
            throw new DataAccessException("Could not load", new RuntimeException("secret-url"));
        };

        String output = type("6/7", saved::add);

        assertTrue(output.contains("Could not load"));
        assertTrue(output.contains("Goodbye."));
        assertFalse(output.contains("secret-url"));
    }

    @Test
    void reportsAMissingSalesperson() {
        String output = type("1/7", saved::add, "nobody");

        assertTrue(output.contains("No salesperson with id nobody"));
        assertEquals(List.of(), saved);
    }

    /** Runs the menu for Amina and returns everything it printed. */
    private String type(String keys, StatementRepository statements) {
        return type(keys, statements, SampleData.AMINA.id());
    }

    /** Runs the menu with the given keys, storage, and salesperson id. */
    private String type(String keys, StatementRepository statements, String salespersonId) {
        StatementPublisher publisher = new StatementPublisher();
        publisher.subscribe(published::add);
        CommissionPlanFactory plans = new CommissionPlanFactory();
        PayoutService payouts = new PayoutService(
                id -> Optional.of(SampleData.AMINA).filter(person -> person.id().equals(id)),
                (id, month) -> sampleDeals(),
                statements,
                plans,
                new CommissionCalculator(),
                publisher);
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new ConsoleMenu(
                new ByteArrayInputStream((keys.replace('/', '\n') + "\n").getBytes()),
                new PrintStream(output), payouts, plans, history, salespersonId, MONTH).run();
        return output.toString();
    }

    /** Returns deals worth 62,000, one of them a new logo. */
    private static List<Deal> sampleDeals() {
        return List.of(
                new Deal("d-1", "sp-amina", "CRM Licence", new BigDecimal("25000.00"),
                        LocalDate.of(2026, 12, 3), true),
                new Deal("d-2", "sp-amina", "Services", new BigDecimal("37000.00"),
                        LocalDate.of(2026, 12, 10), false));
    }
}
