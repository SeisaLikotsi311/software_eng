package com.seisa.scc;

import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.Salesperson;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Sample objects shared by tests that need a finished statement. */
public final class SampleData {
    /** The README's sample salesperson. */
    public static final Salesperson AMINA = new Salesperson(
            "sp-amina", "Amina Dlamini", "TIERED", new BigDecimal("50000.00"));

    private SampleData() {
    }

    /** Returns the README's example statement, with a total of 6,340. */
    public static CommissionStatement statement() {
        return CommissionStatement.builder()
                .salesperson(AMINA)
                .planCode("TIERED")
                .month(YearMonth.of(2026, 12))
                .dealCount(4)
                .revenue(new BigDecimal("62000.00"))
                .baseCommission(new BigDecimal("4840.00"))
                .bonuses(new BigDecimal("1500.00"))
                .build();
    }
}
