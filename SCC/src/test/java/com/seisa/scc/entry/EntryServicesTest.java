package com.seisa.scc.entry;

import com.seisa.scc.SampleData;
import com.seisa.scc.domain.Deal;
import com.seisa.scc.domain.MonthClosedException;
import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.persistence.SalespersonRepository;
import com.seisa.scc.plan.CommissionPlanFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Checks what {@link DealService} and {@link SalespersonService} accept and reject. */
class EntryServicesTest {
    private static final LocalDate TODAY = LocalDate.of(2027, 1, 2);

    private final List<Deal> deals = new ArrayList<>();
    private final List<Salesperson> people = new ArrayList<>();
    /** Counts database lookups, to show when the chain stops early. */
    private int lookups;

    private final SalespersonRepository onlyAmina = id -> {
        lookups++;
        return Optional.of(SampleData.AMINA).filter(person -> person.id().equals(id));
    };
    private final DealService dealService = new DealService(deals::add, onlyAmina,
            (id, month) -> id.equals("sp-amina") && month.equals(YearMonth.of(2026, 10)),
            Clock.fixed(Instant.parse("2027-01-02T10:00:00Z"), ZoneOffset.UTC));
    private final SalespersonService salespersonService =
            new SalespersonService(people::add, new CommissionPlanFactory());

    /** A deal that closed today is allowed. */
    @Test
    void storesAnAcceptedDealWithItsOwnId() {
        NewDeal entered = new NewDeal(" sp-amina ", " CRM ", new BigDecimal("2500.5"), TODAY, true);

        Deal first = dealService.add(entered);
        Deal second = dealService.add(entered);

        assertEquals(new Deal(first.id(), "sp-amina", "CRM", new BigDecimal("2500.50"),
                TODAY, true), first);
        assertNotEquals(first.id(), second.id());
        assertEquals(List.of(first, second), deals);
    }

    @ParameterizedTest(name = "{4}")
    @CsvSource(nullValues = "none", value = {
            "none,     5,              2026-12-31, sp-amina, Product is required",
            "' ',      5,              2026-12-31, sp-amina, Product is required",
            "CRM,      none,           2026-12-31, sp-amina, Amount is required",
            "CRM,      0,              2026-12-31, sp-amina, Amount must be more than zero",
            "CRM,      -5,             2026-12-31, sp-amina, Amount must be more than zero",
            "CRM,      0.001,          2026-12-31, sp-amina, Amount must not have more than two decimals",
            "CRM,      10000000000,    2026-12-31, sp-amina, Amount must not be more than 9999999999.99",
            "CRM,      5,              none,       sp-amina, Close date is required",
            "CRM,      5,              2027-01-03, sp-amina, Close date must not be in the future",
            "CRM,      5,              2026-12-31, none,     Salesperson is required",
            "CRM,      5,              2026-12-31, nobody,   No salesperson with id nobody"
    })
    void rejectsADealAndStoresNothing(
            String product, BigDecimal amount, LocalDate date, String id, String message) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> dealService.add(new NewDeal(id, product, amount, date, false)));

        assertEquals(message, error.getMessage());
        assertEquals(List.of(), deals);
    }

    /** October 2026 is closed in this test. The days on either side are not. */
    @Test
    void rejectsADealForAClosedMonth() {
        for (String open : new String[] {"2026-09-30", "2026-11-01"}) {
            dealService.add(dealOn(LocalDate.parse(open)));
        }

        for (String closed : new String[] {"2026-10-01", "2026-10-31"}) {
            MonthClosedException error = assertThrows(MonthClosedException.class,
                    () -> dealService.add(dealOn(LocalDate.parse(closed))));
            assertEquals("October 2026 is already closed for this salesperson",
                    error.getMessage());
        }
        assertEquals(2, deals.size());
    }

    /** Creates a valid deal for Amina with the given close date. */
    private static NewDeal dealOn(LocalDate closeDate) {
        return new NewDeal("sp-amina", "CRM", BigDecimal.TEN, closeDate, false);
    }

    /** The chain stops at the first problem, so the database is never asked. */
    @Test
    void stopsAtTheFirstFailedCheck() {
        assertThrows(IllegalArgumentException.class,
                () -> dealService.add(new NewDeal("nobody", "CRM", BigDecimal.ZERO, null, false)));

        assertEquals(0, lookups);
    }

    @Test
    void storesAnAcceptedSalesperson() {
        Salesperson added = salespersonService.add(
                new NewSalesperson(" Ben Nkosi ", "FLAT", new BigDecimal("10000")));

        assertEquals(new Salesperson(added.id(), "Ben Nkosi", "FLAT",
                new BigDecimal("10000.00")), added);
        assertEquals(List.of(added), people);
    }

    @ParameterizedTest(name = "{3}")
    @CsvSource(nullValues = "none", value = {
            "none, FLAT, 5,    Name is required",
            "Ben,  GOLD, 5,    Unknown commission plan code: GOLD",
            "Ben,  none, 5,    Unknown commission plan code: null",
            "Ben,  FLAT, none, Monthly quota is required",
            "Ben,  FLAT, 0,    Monthly quota must be more than zero"
    })
    void rejectsASalespersonAndStoresNothing(
            String name, String planCode, BigDecimal quota, String message) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> salespersonService.add(new NewSalesperson(name, planCode, quota)));

        assertEquals(message, error.getMessage());
        assertEquals(List.of(), people);
    }
}
