package com.seisa.scc.plan;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pays a fixed 5% of monthly revenue.
 *
 * <p>
 * This is the simplest {@link CommissionPlan}. It ignores the quota because
 * a flat rate does not change when a target is met. Tiered and quota plans
 * will be separate classes with the same interface.
 */
public final class FlatCommissionPlan implements CommissionPlan {
    public static final String CODE = "FLAT";
    private static final BigDecimal RATE = new BigDecimal("0.05");

    @Override
    public String code() {
        return CODE;
    }

    /**
     * Returns 5% of {@code revenue}, rounded to cents.
     * {@code quota} is accepted and ignored.
     */
    @Override
    public BigDecimal baseCommission(BigDecimal revenue, BigDecimal quota) {
        return revenue.multiply(RATE).setScale(2, RoundingMode.HALF_UP);
    }
}
