package com.seisa.scc.plan;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks each rate of {@link QuotaCommissionPlan}, with extra attention to the
 * thresholds at 100% and 120% of quota.
 */
class QuotaCommissionPlanTest {
    private static final BigDecimal QUOTA = new BigDecimal("50000.00");

    private final CommissionPlan plan = new QuotaCommissionPlan();

    @Test
    void hasQuotaCode() {
        assertEquals("QUOTA", plan.code());
    }

    /** With a quota of 50,000, the 120% threshold is 60,000. */
    @ParameterizedTest(name = "revenue {0} pays {1}")
    @CsvSource({
            "0.00,     0.00",
            "49999.00, 1999.96",
            "50000.00, 3500.00",
            "59999.00, 4199.93",
            "60000.00, 6000.00",
            "62000.00, 6200.00"
    })
    void appliesRateEarnedAgainstQuotaToAllRevenue(BigDecimal revenue, BigDecimal expected) {
        assertEquals(expected, plan.baseCommission(revenue, QUOTA));
    }

    /** The scale of the inputs must not affect whether the quota counts as met. */
    @Test
    void comparesAmountsByValueNotScale() {
        assertEquals(
                new BigDecimal("3500.00"),
                plan.baseCommission(new BigDecimal("50000"), QUOTA));
    }

    /** 10.10 below quota at 4% is 0.404; 10.15 is 0.406. */
    @ParameterizedTest(name = "revenue {0} rounds to {1}")
    @CsvSource({"10.10, 0.40", "10.15, 0.41"})
    void roundsToCents(BigDecimal revenue, BigDecimal expected) {
        assertEquals(expected, plan.baseCommission(revenue, QUOTA));
    }
}
