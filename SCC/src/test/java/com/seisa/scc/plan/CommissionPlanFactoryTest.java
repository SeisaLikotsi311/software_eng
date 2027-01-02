package com.seisa.scc.plan;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that {@link CommissionPlanFactory} maps each known code to its plan and
 * rejects everything else.
 */
class CommissionPlanFactoryTest {
    private final CommissionPlanFactory factory = new CommissionPlanFactory();

    @Test
    void createsThePlanForEachCode() {
        assertInstanceOf(FlatCommissionPlan.class, factory.create("FLAT"));
        assertInstanceOf(TieredCommissionPlan.class, factory.create("TIERED"));
        assertInstanceOf(QuotaCommissionPlan.class, factory.create("QUOTA"));
    }

    /** The created plan must report the same code it was requested with. */
    @ParameterizedTest
    @ValueSource(strings = {"FLAT", "TIERED", "QUOTA"})
    void createdPlanReportsTheRequestedCode(String code) {
        assertEquals(code, factory.create(code).code());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"tiered", " FLAT", "TEIRED"})
    void rejectsUnknownCodes(String code) {
        assertThrows(IllegalArgumentException.class, () -> factory.create(code));
    }

    @Test
    void listsEveryCode() {
        assertEquals(List.of("FLAT", "TIERED", "QUOTA"), factory.codes());
    }

    /** The message names the bad code so the stored value is easy to find. */
    @Test
    void namesTheUnknownCodeInTheError() {
        IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> factory.create("TEIRED"));

        assertTrue(error.getMessage().contains("TEIRED"));
    }
}
