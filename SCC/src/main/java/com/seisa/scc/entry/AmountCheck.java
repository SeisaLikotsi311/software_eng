package com.seisa.scc.entry;

/** Rejects a deal whose amount is missing, not above zero, too large, or too precise. */
final class AmountCheck extends DealCheck {
    @Override
    protected void verify(NewDeal deal) {
        EntryRules.requireAmount("Amount", deal.amount());
    }
}
