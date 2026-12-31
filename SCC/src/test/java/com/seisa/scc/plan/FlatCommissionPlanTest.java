package com.seisa.scc.plan;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlatCommissionPlanTest {
    private final FlatCommissionPlan plan = new FlatCommissionPlan();

    @Test
    void paysFivePercentOfRevenue() {
        BigDecimal commission = plan.baseCommission(new BigDecimal("62000.00"), new BigDecimal("50000.00"));

        assertEquals(new BigDecimal("3100.00"), commission);
        assertEquals("FLAT", plan.code());
    }
}
