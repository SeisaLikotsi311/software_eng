package com.seisa.scc.entry;

/**
 * One step in checking a new deal. This is the Chain of Responsibility pattern.
 *
 * <p>Each check looks at one thing. It either rejects the deal, which stops the
 * chain, or hands the deal to the next check. A check does not know what comes before
 * or after it, so checks can be added, removed, or reordered without editing the
 * others.
 */
abstract class DealCheck {
    /** The check that runs after this one, or {@code null} at the end of the chain. */
    private DealCheck next;

    /**
     * Links checks in the order given.
     *
     * @return the first check, which starts the whole chain
     */
    static DealCheck chain(DealCheck first, DealCheck... others) {
        DealCheck last = first;
        for (DealCheck check : others) {
            last.next = check;
            last = check;
        }
        return first;
    }

    /**
     * Runs this check, then the rest of the chain.
     *
     * @throws IllegalArgumentException when a check finds a wrong value
     * @throws com.seisa.scc.domain.MonthClosedException when the deal's month is closed
     */
    final void check(NewDeal deal) {
        verify(deal);
        if (next != null) {
            next.check(deal);
        }
    }

    /**
     * Checks one thing about the deal and returns normally when it is acceptable.
     *
     * @throws IllegalArgumentException when it is not, with a message for the user
     */
    protected abstract void verify(NewDeal deal);
}
