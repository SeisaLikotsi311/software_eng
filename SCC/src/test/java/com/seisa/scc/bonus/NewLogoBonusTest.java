package com.seisa.scc.bonus;

import com.seisa.scc.domain.Deal;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks that {@link NewLogoBonus} pays for new-logo deals and nothing else. */
class NewLogoBonusTest {
    private final Bonus bonus = new NewLogoBonus();

    @Test
    void paysForEachNewLogoDeal() {
        assertEquals(new BigDecimal("1000.00"),
                amountFor(List.of(deal(true), deal(false), deal(true))));
    }

    @Test
    void paysNothingWithoutNewLogoDeals() {
        assertEquals(new BigDecimal("0.00"), amountFor(List.of(deal(false))));
    }

    @Test
    void paysNothingWithoutDeals() {
        assertEquals(new BigDecimal("0.00"), amountFor(List.of()));
    }

    /** Calculates the bonus; revenue is below quota to show that neither matters. */
    private BigDecimal amountFor(List<Deal> deals) {
        return bonus.amount(deals, new BigDecimal("100.00"), new BigDecimal("50000.00"));
    }

    /** Creates a deal where only the new-logo flag varies. */
    private static Deal deal(boolean newLogo) {
        return new Deal("d-1", "sp-1", "Product", new BigDecimal("100.00"),
                LocalDate.of(2026, 12, 10), newLogo);
    }
}
