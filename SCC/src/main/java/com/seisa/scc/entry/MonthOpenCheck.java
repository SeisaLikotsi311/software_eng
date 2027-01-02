package com.seisa.scc.entry;

import com.seisa.scc.domain.MonthClosedException;
import com.seisa.scc.persistence.ClosedMonths;

import java.time.YearMonth;

/**
 * Rejects a deal for a month that is already closed, because it would never be paid. It
 * needs the close date, so it must come after {@link CloseDateCheck}.
 */
final class MonthOpenCheck extends DealCheck {
    private final ClosedMonths closedMonths;

    /**
     * @param closedMonths knows which months are closed
     */
    MonthOpenCheck(ClosedMonths closedMonths) {
        this.closedMonths = closedMonths;
    }

    /**
     * {@inheritDoc}
     *
     * @throws MonthClosedException when the month is closed
     */
    @Override
    protected void verify(NewDeal deal) {
        YearMonth month = YearMonth.from(deal.closeDate());
        if (closedMonths.isClosed(deal.salespersonId().strip(), month)) {
            throw new MonthClosedException(month, "this salesperson");
        }
    }
}
