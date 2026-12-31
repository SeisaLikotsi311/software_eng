package com.seisa.scc.plan;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks each revenue band of {@link TieredCommissionPlan}, with extra attention
 * to the limits at 20,000 and 50,000.
 */
class TieredCommissionPlanTest {
    private static final BigDecimal QUOTA = new BigDecimal("50000.00");

    private final CommissionPlan plan = new TieredCommissionPlan();

    @Test
    void hasTieredCode() {
        assertEquals("TIERED", plan.code());
    }

    /** Covers no revenue, each band, both limits, and one unit past each limit. */
    @ParameterizedTest(name = "revenue {0} pays {1}")
    @CsvSource({
            "0.00,     0.00",
            "10000.00, 500.00",
            "20000.00, 1000.00",
            "20001.00, 1000.08",
            "50000.00, 3400.00",
            "50001.00, 3400.12",
            "62000.00, 4840.00"
    })
    void paysEachBandAtItsOwnRate(BigDecimal revenue, BigDecimal expected) {
        assertEquals(expected, plan.baseCommission(revenue, QUOTA));
    }

    /** 10.10 at 5% is 0.505, which rounds up to 0.51. */
    @Test
    void roundsHalfUpToCents() {
        assertEquals(new BigDecimal("0.51"), plan.baseCommission(new BigDecimal("10.10"), QUOTA));
    }

    @Test
    void ignoresQuota() {
        BigDecimal revenue = new BigDecimal("62000.00");

        assertEquals(
                plan.baseCommission(revenue, QUOTA),
                plan.baseCommission(revenue, new BigDecimal("100000.00")));
    }
}
