package com.seisa.scc.bonus;

import com.seisa.scc.domain.Deal;

import java.math.BigDecimal;
import java.util.List;

/**
 * An extra amount added after base commission.
 *
 * <p>Each bonus is its own rule. The calculator can apply zero, one, or several
 * bonuses and add their amounts. A bonus does not change the commission plan.
 */
public interface Bonus {
    /**
     * Calculates this bonus for the month.
     *
     * @param deals deals included in the month; some bonuses inspect flags on them
     * @param revenue total closed revenue for those deals
     * @param quota the salesperson's monthly quota
     * @return the bonus amount, or zero when the bonus does not apply
     */
    BigDecimal amount(List<Deal> deals, BigDecimal revenue, BigDecimal quota);
}
