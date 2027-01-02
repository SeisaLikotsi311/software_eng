package com.seisa.scc.calculation;

import com.seisa.scc.bonus.Bonus;
import com.seisa.scc.plan.CommissionPlan;

import java.time.YearMonth;
import java.util.List;

/**
 * What to calculate. A preview and a close take the same request, so what was previewed
 * can be closed with exactly the same choices.
 *
 * @param salespersonId who to calculate for
 * @param month which month
 * @param plan plan to use, or {@code null} for the salesperson's own plan
 * @param bonuses bonuses to apply; empty when none are chosen
 */
public record PayoutRequest(
        String salespersonId, YearMonth month, CommissionPlan plan, List<Bonus> bonuses) {
}
