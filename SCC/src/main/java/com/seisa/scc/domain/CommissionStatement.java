package com.seisa.scc.domain;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * The finished payout for one salesperson and one month.
 *
 * <p>This is the result the app prints, notifies, and saves. It records the
 * numbers that were used so a reader can see how {@code totalPayout} was reached:
 * base commission plus bonuses. It does not recalculate those amounts.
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
}
