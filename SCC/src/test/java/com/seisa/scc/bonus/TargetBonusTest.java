package com.seisa.scc.bonus;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks {@link TargetBonus} below, at, and above a quota of 50,000. */
class TargetBonusTest {
    private final Bonus bonus = new TargetBonus();

    /** The unscaled 50000 checks that amounts are compared by value, not scale. */
    @ParameterizedTest(name = "revenue {0} pays {1}")
    @CsvSource({
            "0.00,      0.00",
            "49999.99,  0.00",
            "50000.00,  1000.00",
            "50000,     1000.00",
            "150000.00, 1000.00"
    })
    void paysOnceWhenQuotaIsMet(BigDecimal revenue, BigDecimal expected) {
        assertEquals(expected, bonus.amount(List.of(), revenue, new BigDecimal("50000.00")));
    }
}
