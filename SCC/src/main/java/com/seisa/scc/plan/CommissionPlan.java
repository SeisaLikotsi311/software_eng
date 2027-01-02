package com.seisa.scc.plan;

import java.math.BigDecimal;

/**
 * One rule for turning a month of revenue into base commission.
 *
 * <p>Each plan is a Strategy. Flat, tiered, and quota plans all implement this
 * interface, so {@code CommissionCalculator} can call {@link #baseCommission}
 * without asking which concrete plan it is holding. A new plan is a new class.
 *
 * <p>Every plan receives the quota so they share one method. A plan that does
 * not use quota, such as flat rate, ignores that argument.
 *
 * <p>Liskov Substitution means every plan must keep the promise made by
 * {@link #baseCommission}: accept any revenue and quota, and return an amount
 * rounded to cents. That is why one plan can replace another safely.
 */
public interface CommissionPlan {
    /**
     * Stable code stored on a salesperson, such as {@code FLAT}.
     */
    String code();

    /**
     * Calculates base commission for the month, before bonuses.
     *
     * @param revenue total closed revenue for the month
     * @param quota the salesperson's monthly quota; unused by some plans
     * @return base commission, rounded to cents
     */
    BigDecimal baseCommission(BigDecimal revenue, BigDecimal quota);
}
