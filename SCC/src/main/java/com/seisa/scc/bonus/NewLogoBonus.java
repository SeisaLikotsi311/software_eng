package com.seisa.scc.bonus;

import com.seisa.scc.domain.Deal;

import java.math.BigDecimal;
import java.util.List;

/**
 * Pays 500 for each deal marked as a new logo, meaning a new customer.
 *
 * <p>This {@link Bonus} only looks at the deals. The size of a deal does not
 * matter, and neither do the month's revenue and quota.
 */
public final class NewLogoBonus implements Bonus {
    /** Code used to request this bonus from {@link BonusFactory}. */
    public static final String CODE = "NEW_LOGO";

    /** Amount paid for each new-logo deal. */
    private static final BigDecimal AMOUNT_PER_DEAL = new BigDecimal("500.00");

    /**
     * Returns 500 times the number of new-logo deals, or 0.00 when there are none.
     * {@code revenue} and {@code quota} are accepted and ignored.
     */
    @Override
    public BigDecimal amount(List<Deal> deals, BigDecimal revenue, BigDecimal quota) {
        long newLogoDeals = deals.stream().filter(Deal::newLogo).count();
        return AMOUNT_PER_DEAL.multiply(BigDecimal.valueOf(newLogoDeals));
    }
}
