package com.seisa.scc.bonus;

import com.seisa.scc.domain.Deal;

import java.math.BigDecimal;
import java.util.List;

/**
 * Pays 1,000 once when monthly revenue meets or exceeds quota.
 *
 * <p>The amount is fixed, so going further past the quota does not increase it.
 * This {@link Bonus} works with every commission plan, not only the quota plan.
 */
public final class TargetBonus implements Bonus {
    /** Code used to request this bonus from {@link BonusFactory}. */
    public static final String CODE = "TARGET";

    /** Amount paid when the quota is met. */
    private static final BigDecimal TARGET_MET_AMOUNT = new BigDecimal("1000.00");
    /** Amount returned when the quota is missed. */
    private static final BigDecimal NO_BONUS = new BigDecimal("0.00");

    /**
     * Returns 1,000 when {@code revenue} is at least {@code quota}, otherwise 0.00.
     * {@code deals} is accepted and ignored.
     */
    @Override
    public BigDecimal amount(List<Deal> deals, BigDecimal revenue, BigDecimal quota) {
        return revenue.compareTo(quota) >= 0 ? TARGET_MET_AMOUNT : NO_BONUS;
    }
}
