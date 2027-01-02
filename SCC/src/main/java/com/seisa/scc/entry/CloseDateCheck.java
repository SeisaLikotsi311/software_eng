package com.seisa.scc.entry;

import java.time.Clock;
import java.time.LocalDate;

/** Rejects a deal without a close date, or with one in the future: it has not closed yet. */
final class CloseDateCheck extends DealCheck {
    private final Clock clock;

    /**
     * @param clock supplies today's date; tests pass a fixed one
     */
    CloseDateCheck(Clock clock) {
        this.clock = clock;
    }

    @Override
    protected void verify(NewDeal deal) {
        if (deal.closeDate() == null) {
            throw new IllegalArgumentException("Close date is required");
        }
        if (deal.closeDate().isAfter(LocalDate.now(clock))) {
            throw new IllegalArgumentException("Close date must not be in the future");
        }
    }
}
