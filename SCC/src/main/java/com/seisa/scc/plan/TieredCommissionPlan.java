package com.seisa.scc.plan;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pays a higher rate on each successive band of monthly revenue.
 *
 * <ul>
 *   <li>5% on revenue up to 20,000</li>
 *   <li>8% on revenue from 20,000 to 50,000</li>
 *   <li>12% on revenue above 50,000</li>
 * </ul>
 *
 * <p>The bands are marginal: reaching a higher band only changes the rate for
 * the revenue inside that band. Revenue of 62,000 therefore pays
 * 1,000 + 2,400 + 1,440 = 4,840.
 *
 * <p>The band limits are fixed, so this {@link CommissionPlan} ignores the quota.
 */
public final class TieredCommissionPlan implements CommissionPlan {
    /** Plan code stored on a salesperson who is paid by this plan. */
    public static final String CODE = "TIERED";

    /** Revenue at which the first band ends and the second begins. */
    private static final BigDecimal FIRST_LIMIT = new BigDecimal("20000");
    /** Revenue at which the second band ends and the third begins. */
    private static final BigDecimal SECOND_LIMIT = new BigDecimal("50000");

    private static final BigDecimal FIRST_RATE = new BigDecimal("0.05");
    private static final BigDecimal SECOND_RATE = new BigDecimal("0.08");
    private static final BigDecimal THIRD_RATE = new BigDecimal("0.12");

    @Override
    public String code() {
        return CODE;
    }

    /**
     * Adds the commission earned in each band, then rounds the sum to cents.
     * Rounding once at the end avoids building up a rounding error per band.
     * {@code quota} is accepted and ignored.
     */
    @Override
    public BigDecimal baseCommission(BigDecimal revenue, BigDecimal quota) {
        BigDecimal firstBand = revenue.min(FIRST_LIMIT);
        BigDecimal secondBand = revenueAbove(FIRST_LIMIT, revenue.min(SECOND_LIMIT));
        BigDecimal thirdBand = revenueAbove(SECOND_LIMIT, revenue);

        return firstBand.multiply(FIRST_RATE)
                .add(secondBand.multiply(SECOND_RATE))
                .add(thirdBand.multiply(THIRD_RATE))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Returns the part of {@code revenue} above {@code limit}, or zero when
     * revenue does not reach that limit.
     */
    private static BigDecimal revenueAbove(BigDecimal limit, BigDecimal revenue) {
        return revenue.subtract(limit).max(BigDecimal.ZERO);
    }
}
