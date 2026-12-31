package com.seisa.scc.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Checks that the {@link CommissionStatement} builder produces complete, consistent statements. */
class CommissionStatementTest {
    private static final Salesperson AMINA =
            new Salesperson("sp-1", "Amina Dlamini", "TIERED", new BigDecimal("50000.00"));

    /** Compares against the full record, so a value landing in the wrong field fails. */
    @Test
    void buildsStatementAndDerivesTotal() {
        CommissionStatement statement = completeBuilder().build();

        assertEquals(
                new CommissionStatement(
                        "sp-1", "Amina Dlamini", "TIERED", YearMonth.of(2026, 12), 4,
                        new BigDecimal("62000.00"), new BigDecimal("4840.00"),
                        new BigDecimal("1500.00"), new BigDecimal("6340.00")),
                statement);
    }

    @Test
    void rejectsMissingValueAndNamesIt() {
        CommissionStatement.Builder builder = completeBuilder().month(null);

        NullPointerException error = assertThrows(NullPointerException.class, builder::build);

        assertEquals("month", error.getMessage());
    }

    /** Returns a builder with every required value set. */
    private static CommissionStatement.Builder completeBuilder() {
        return CommissionStatement.builder()
                .salesperson(AMINA)
                .planCode("TIERED")
                .month(YearMonth.of(2026, 12))
                .dealCount(4)
                .revenue(new BigDecimal("62000.00"))
                .baseCommission(new BigDecimal("4840.00"))
                .bonuses(new BigDecimal("1500.00"));
    }
}
