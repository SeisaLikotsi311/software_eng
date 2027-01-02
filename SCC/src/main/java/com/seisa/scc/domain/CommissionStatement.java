package com.seisa.scc.domain;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;

/**
 * The finished payout for one salesperson and one month.
 *
 * <p>This is the result the app prints, notifies, and saves. It records the
 * numbers that were used so a reader can see how {@code totalPayout} was reached:
 * base commission plus bonuses. It does not recalculate those amounts.
 *
 * <p>Create one with {@link #builder()}, which names each value and works out the
 * total. The record constructor takes several values of the same type in a row,
 * so it is easy to pass them in the wrong order.
 *
 * @param salespersonId who was paid
 * @param salespersonName name printed on the statement
 * @param planCode plan that produced {@code baseCommission}
 * @param month month the deals belong to
 * @param dealCount how many deals were included
 * @param revenue sum of those deal amounts
 * @param baseCommission amount from the commission plan, before bonuses
 * @param bonuses sum of every applied bonus
 * @param totalPayout {@code baseCommission} plus {@code bonuses}
 */
public record CommissionStatement(
        String salespersonId,
        String salespersonName,
        String planCode,
        YearMonth month,
        int dealCount,
        BigDecimal revenue,
        BigDecimal baseCommission,
        BigDecimal bonuses,
        BigDecimal totalPayout) {

    /** Returns an empty builder. */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Assembles a {@link CommissionStatement} one named value at a time. This is
     * the Builder pattern.
     *
     * <p>Every value is required. The total has no setter: {@link #build()}
     * derives it, so a built statement always adds up.
     */
    public static final class Builder {
        private Salesperson salesperson;
        private String planCode;
        private YearMonth month;
        private Integer dealCount;
        private BigDecimal revenue;
        private BigDecimal baseCommission;
        private BigDecimal bonuses;

        private Builder() {
        }

        /** Sets who was paid. The statement keeps their id and name. */
        public Builder salesperson(Salesperson salesperson) {
            this.salesperson = salesperson;
            return this;
        }

        /** Sets the code of the plan that produced the base commission. */
        public Builder planCode(String planCode) {
            this.planCode = planCode;
            return this;
        }

        /** Sets the month the deals belong to. */
        public Builder month(YearMonth month) {
            this.month = month;
            return this;
        }

        /** Sets how many deals were included. */
        public Builder dealCount(int dealCount) {
            this.dealCount = dealCount;
            return this;
        }

        /** Sets the sum of the deal amounts. */
        public Builder revenue(BigDecimal revenue) {
            this.revenue = revenue;
            return this;
        }

        /** Sets the amount from the commission plan, before bonuses. */
        public Builder baseCommission(BigDecimal baseCommission) {
            this.baseCommission = baseCommission;
            return this;
        }

        /** Sets the sum of every applied bonus, or zero when there are none. */
        public Builder bonuses(BigDecimal bonuses) {
            this.bonuses = bonuses;
            return this;
        }

        /**
         * Creates the statement, with a total of base commission plus bonuses.
         *
         * @throws NullPointerException when a value is missing; the message names it
         */
        public CommissionStatement build() {
            Objects.requireNonNull(salesperson, "salesperson");
            Objects.requireNonNull(planCode, "planCode");
            Objects.requireNonNull(month, "month");
            Objects.requireNonNull(dealCount, "dealCount");
            Objects.requireNonNull(revenue, "revenue");
            Objects.requireNonNull(baseCommission, "baseCommission");
            Objects.requireNonNull(bonuses, "bonuses");

            return new CommissionStatement(
                    salesperson.id(),
                    salesperson.name(),
                    planCode,
                    month,
                    dealCount,
                    revenue,
                    baseCommission,
                    bonuses,
                    baseCommission.add(bonuses));
        }
    }
}
