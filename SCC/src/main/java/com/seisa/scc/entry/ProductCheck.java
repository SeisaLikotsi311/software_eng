package com.seisa.scc.entry;

/** Rejects a deal that does not say what was sold. */
final class ProductCheck extends DealCheck {
    @Override
    protected void verify(NewDeal deal) {
        EntryRules.requireText("Product", deal.product());
    }
}
