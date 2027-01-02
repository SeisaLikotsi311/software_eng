package com.seisa.scc.console;

import com.seisa.scc.SampleData;
import com.seisa.scc.calculation.CommissionCalculator;
import com.seisa.scc.calculation.PayoutService;
import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.Deal;
import com.seisa.scc.domain.MonthClosedException;
import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.domain.SavedStatement;
import com.seisa.scc.entry.DealService;
import com.seisa.scc.entry.SalespersonService;
import com.seisa.scc.notify.StatementPublisher;
import com.seisa.scc.persistence.DataAccessException;
import com.seisa.scc.persistence.SalespersonRepository;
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
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Types choices into {@link ConsoleMenu} and checks the statements that result.
 * It uses the real {@link PayoutService} with in-memory repositories.
 */
class ConsoleMenuTest {
    private static final YearMonth MONTH = YearMonth.of(2026, 12);

    /** Everyone the menu can choose from. Starts with Amina. */
    private final List<Salesperson> people = new ArrayList<>(List.of(SampleData.AMINA));
    private final List<Deal> addedDeals = new ArrayList<>();
    private final List<CommissionStatement> saved = new ArrayList<>();
    private final List<CommissionStatement> published = new ArrayList<>();
    /** Makes today 2 January 2027 in every test. */
    private final Clock clock =
            Clock.fixed(Instant.parse("2027-01-02T10:00:00Z"), ZoneOffset.UTC);
    /** What the menu reads for option 6. Tests replace it when they need history. */
    private StatementHistory history = limit -> List.of();

    /** Each slash in {@code keys} stands for pressing Enter. */
    @ParameterizedTest(name = "{0} pays {1} + {2} on {3}")
    @CsvSource({
            "11/y/0,           4840.00, 0.00,    TIERED",
            "2/flat/11/y/0,    3100.00, 0.00,    FLAT",
            "2/TIERED/11/y/0,  4840.00, 0.00,    TIERED",
            "2/quota/11/y/0,   6200.00, 0.00,    QUOTA",
            "3/11/y/0,         4840.00, 500.00,  TIERED",
            "4/11/y/0,         4840.00, 1000.00, TIERED",
            "3/4/11/y/0,       4840.00, 1500.00, TIERED",
            "3/4/3/11/y/0,     4840.00, 1000.00, TIERED"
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

    /** The quick preview ignores the chosen plan; option 5 uses it. */
    @ParameterizedTest(name = "{0} previews {1}")
    @CsvSource({"1/0, 6340.00", "2/flat/3/1/0, 6340.00", "2/flat/5/0, 3100.00"})
    void previewsWithoutSavingOrPublishing(String keys, String total) {
        String output = type(keys, saved::add);

        assertTrue(output.contains("Preview, not saved"));
        assertTrue(output.contains("Total payout: " + total));
        assertEquals(List.of(), saved);
        assertEquals(List.of(), published);
    }

    /** No and a blank answer both leave the month open. */
    @ParameterizedTest
    @CsvSource({"11/n/0", "11//0"})
    void closesNothingWithoutAYes(String keys) {
        type(keys, saved::add);

        assertEquals(List.of(), saved);
        assertEquals(List.of(), published);
    }

    /** January 2027 is still running and February has not started. Previews still work. */
    @ParameterizedTest
    @CsvSource({"2027-01, January 2027", "2027-02, February 2027"})
    void closesOnlyMonthsThatHaveEnded(String month, String name) {
        String output = type("8/" + month + "/5/11/y/0", saved::add);

        assertTrue(output.contains(name + " has not ended yet, so it cannot be closed"));
        assertTrue(output.contains("Preview, not saved"));
        assertEquals(List.of(), saved);
        assertEquals(List.of(), published);
    }

    @Test
    void explainsThatAMonthIsAlreadyClosed() {
        String output = type("11/y/0", statement -> {
            throw new MonthClosedException(MONTH, "Amina Dlamini");
        });

        assertTrue(output.contains("December 2026 is already closed for Amina Dlamini"));
        assertEquals(List.of(), published);
    }

    @Test
    void keepsTheCurrentPlanWhenTheCodeIsUnknown() {
        String output = type("2/flat/2/gold/11/y/0", saved::add);

        assertTrue(output.contains("Unknown commission plan code: GOLD"));
        assertEquals("FLAT", saved.getFirst().planCode());
    }

    @Test
    void explainsInvalidChoicesAndContinues() {
        String output = type("99//0", saved::add);

        assertEquals(2, output.lines()
                .filter(line -> line.contains("Enter a number from 0 to 11.")).count());
        assertTrue(output.contains("Goodbye."));
    }

    /** Input can end without option 0, for example when the user presses Ctrl+D. */
    @ParameterizedTest
    @CsvSource({"3", "2"})
    void exitsWhenInputEnds(String keys) {
        assertTrue(type(keys, saved::add).contains("Goodbye."));
    }

    /** A failed save must not be announced, and must not reveal the database error. */
    @Test
    void survivesAFailedSaveWithoutPublishing() {
        String output = type("11/y/0", statement -> {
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

        String output = type("6/0", saved::add);

        assertTrue(output.contains("Total payout"));
        assertTrue(output.contains("6340.00"));
        assertEquals(List.of(), saved);
    }

    @Test
    void survivesAHistoryThatCannotBeLoaded() {
        history = limit -> {
            throw new DataAccessException("Could not load", new RuntimeException("secret-url"));
        };

        String output = type("6/0", saved::add);

        assertTrue(output.contains("Could not load"));
        assertTrue(output.contains("Goodbye."));
        assertFalse(output.contains("secret-url"));
    }

    @Test
    void goesBackToTheOwnPlanWhenTheCodeIsBlank() {
        type("2/flat/2//11/y/0", saved::add);

        assertEquals("TIERED", saved.getFirst().planCode());
    }

    @Test
    void explainsThatThereAreNoSalespeople() {
        people.clear();

        String output = type("1/7/10/0", saved::add);

        assertEquals(3, output.lines()
                .filter(line -> line.contains("There are no salespeople yet")).count());
        assertEquals(List.of(), saved);
    }

    /** Also types two invalid numbers first, which must be asked again. */
    @Test
    void calculatesForTheChosenSalespersonAndMonth() {
        people.add(new Salesperson("sp-2", "Ben Nkosi", "FLAT", new BigDecimal("10000.00")));

        type("7/9/x/2/8/2026-11/11/y/0", saved::add);

        assertEquals("sp-2", saved.getFirst().salespersonId());
        assertEquals("FLAT", saved.getFirst().planCode());
        assertEquals(YearMonth.of(2026, 11), saved.getFirst().month());
    }

    /** The new person is selected, so the next calculation is theirs. */
    @Test
    void addsASalespersonAndSelectsThem() {
        String output = type("9/Ben Nkosi/gold/flat/lots/10000/11/y/0", saved::add);

        assertTrue(output.contains("Enter one of: FLAT, TIERED, QUOTA"));
        assertTrue(output.contains("Enter a number such as 2500.00."));
        assertTrue(output.contains("Added Ben Nkosi."));
        assertEquals("Ben Nkosi", saved.getFirst().salespersonName());
        assertEquals("FLAT", saved.getFirst().planCode());
    }

    @Test
    void addsADealForTheSelectedSalesperson() {
        String output = type("10/CRM/2500.5/31 Dec/2026-12-31/maybe/Y/0", saved::add);

        assertTrue(output.contains("Enter a date such as 2026-12-31."));
        assertTrue(output.contains("Enter y or n."));
        assertTrue(output.contains("Added CRM, 2500.50, for Amina Dlamini."));
        Deal added = addedDeals.getFirst();
        assertEquals("sp-amina", added.salespersonId());
        assertEquals(LocalDate.of(2026, 12, 31), added.closeDate());
        assertTrue(added.newLogo());
    }

    @Test
    void explainsARejectedDeal() {
        String output = type("10/CRM/-5/2026-12-31/n/0", saved::add);

        assertTrue(output.contains("Amount must be more than zero"));
        assertEquals(List.of(), addedDeals);
    }

    @Test
    void cancelsAFormWhenAnAnswerIsBlank() {
        String output = type("10/CRM//9//8//7//0", saved::add);

        assertEquals(4, output.lines().filter(line -> line.endsWith("Cancelled.")).count());
        assertEquals(List.of(), addedDeals);
        assertEquals(1, people.size());
    }

    /** Runs the menu with the given keys and statement storage, and returns what it printed. */
    private String type(String keys, StatementRepository statements) {
        StatementPublisher publisher = new StatementPublisher();
        publisher.subscribe(published::add);
        CommissionPlanFactory plans = new CommissionPlanFactory();
        SalespersonRepository salespeople =
                id -> people.stream().filter(person -> person.id().equals(id)).findFirst();
        PayoutService payouts = new PayoutService(
                salespeople,
                (id, month) -> sampleDeals(),
                statements,
                plans,
                new CommissionCalculator(),
                publisher,
                clock);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(output);
        ConsoleInput input = new ConsoleInput(
                new ByteArrayInputStream((keys.replace('/', '\n') + "\n").getBytes()), out);
        EntryForms forms = new EntryForms(
                input,
                out,
                new SalespersonService(people::add, plans),
                new DealService(addedDeals::add, salespeople, (id, month) -> false, clock),
                plans);

        new ConsoleMenu(input, out, payouts, plans, () -> List.copyOf(people), history,
                forms, new StatementPrinter(out), MONTH).run();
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
