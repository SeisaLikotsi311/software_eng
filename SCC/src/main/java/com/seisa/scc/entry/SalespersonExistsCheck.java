package com.seisa.scc.entry;

import com.seisa.scc.persistence.SalespersonRepository;

/**
 * Rejects a deal for someone who is not in the system. It comes after the simple checks,
 * because it needs the database.
 */
final class SalespersonExistsCheck extends DealCheck {
    private final SalespersonRepository salespeople;

    /**
     * @param salespeople looks up the person on the deal
     */
    SalespersonExistsCheck(SalespersonRepository salespeople) {
        this.salespeople = salespeople;
    }

    @Override
    protected void verify(NewDeal deal) {
        String id = EntryRules.requireText("Salesperson", deal.salespersonId());
        if (salespeople.findById(id).isEmpty()) {
            throw new IllegalArgumentException("No salesperson with id " + id);
        }
    }
}
