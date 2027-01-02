package com.seisa.scc.calculation;

import com.seisa.scc.bonus.Bonus;
import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.Deal;
import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.plan.CommissionPlan;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/**
 * Calculates the payout for one salesperson and one month.
 *
 * <p>The calculator only coordinates. It sums the deals, asks the
 * {@link CommissionPlan} for base commission, asks each {@link Bonus} for its
 * amount, and assembles a {@link CommissionStatement}. It depends on the plan
 * and bonus interfaces (Dependency Inversion), so a new plan or bonus needs no
 * change here (Open/Closed).
 *
 * <p>Loading deals, choosing the plan, printing, saving, and notifying belong
 * to other classes (Single Responsibility). That also means this class can be
 * tested without a database.
 */
public final class CommissionCalculator {
    /** Starting value for sums; its scale makes an empty sum print as 0.00. */
    private static final BigDecimal ZERO_AMOUNT = new BigDecimal("0.00");

    /**
     * Calculates one month's statement.
     *
     * <p>The caller supplies deals already filtered to this salesperson and
     * month, as {@code DealRepository} returns them. They are not filtered again.
     *
     * <p>The statement records the code of {@code plan}, not the salesperson's
     * stored code, so it always names the rule that was really used.
     *
     * @param salesperson who is being paid; supplies the quota
     * @param month month the deals belong to
     * @param deals deals closed that month; may be empty
     * @param plan rule that produces base commission
     * @param bonuses bonuses to apply; empty when none are switched on
     * @return the finished statement
     */
    public CommissionStatement calculate(
            Salesperson salesperson,
            YearMonth month,
            List<Deal> deals,
            CommissionPlan plan,
            List<Bonus> bonuses) {
        BigDecimal quota = salesperson.monthlyQuota();
        BigDecimal revenue = totalRevenue(deals);

        return CommissionStatement.builder()
                .salesperson(salesperson)
                .planCode(plan.code())
                .month(month)
                .dealCount(deals.size())
                .revenue(revenue)
                .baseCommission(plan.baseCommission(revenue, quota))
                .bonuses(totalBonuses(bonuses, deals, revenue, quota))
                .build();
    }

    /** Adds up the deal amounts, or returns 0.00 when there are no deals. */
    private static BigDecimal totalRevenue(List<Deal> deals) {
        return deals.stream()
                .map(Deal::amount)
                .reduce(ZERO_AMOUNT, BigDecimal::add);
    }

    /** Adds up every bonus amount, or returns 0.00 when there are no bonuses. */
    private static BigDecimal totalBonuses(
            List<Bonus> bonuses, List<Deal> deals, BigDecimal revenue, BigDecimal quota) {
        return bonuses.stream()
                .map(bonus -> bonus.amount(deals, revenue, quota))
                .reduce(ZERO_AMOUNT, BigDecimal::add);
    }
}
