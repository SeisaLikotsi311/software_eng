package com.seisa.scc.plan;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pays one rate on all monthly revenue, chosen by comparing revenue to quota.
 *
 * <ul>
 *   <li>4% when revenue is below quota</li>
 *   <li>7% when revenue meets or exceeds quota</li>
 *   <li>10% when revenue is at least 120% of quota</li>
 * </ul>
 *
 * <p>Unlike {@link TieredCommissionPlan}, the chosen rate applies to every unit
 * of revenue, not only to the part above a threshold. This is the
 * {@link CommissionPlan} that uses the quota argument.
 */
public final class QuotaCommissionPlan implements CommissionPlan {
    /** Plan code stored on a salesperson who is paid by this plan. */
    public static final String CODE = "QUOTA";

    /** Multiple of quota that earns the highest rate: 120%. */
    private static final BigDecimal STRETCH_MULTIPLE = new BigDecimal("1.20");

    private static final BigDecimal BELOW_QUOTA_RATE = new BigDecimal("0.04");
    private static final BigDecimal QUOTA_MET_RATE = new BigDecimal("0.07");
    private static final BigDecimal STRETCH_RATE = new BigDecimal("0.10");

    @Override
    public String code() {
        return CODE;
    }

    /**
     * Applies the rate earned against {@code quota} to all of {@code revenue},
     * rounded to cents.
     */
    @Override
    public BigDecimal baseCommission(BigDecimal revenue, BigDecimal quota) {
        return revenue.multiply(rateFor(revenue, quota)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Chooses the rate. The highest threshold is checked first because revenue
     * that reaches 120% of quota has also met the quota itself.
     *
     * <p>{@code compareTo} is used instead of {@code equals} because
     * {@code BigDecimal.equals} treats 50000 and 50000.00 as different values.
     */
    private static BigDecimal rateFor(BigDecimal revenue, BigDecimal quota) {
        if (revenue.compareTo(quota.multiply(STRETCH_MULTIPLE)) >= 0) {
            return STRETCH_RATE;
        }
        if (revenue.compareTo(quota) >= 0) {
            return QUOTA_MET_RATE;
        }
        return BELOW_QUOTA_RATE;
    }
}
