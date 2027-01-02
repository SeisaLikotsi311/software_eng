package com.seisa.scc.entry;

import com.seisa.scc.domain.Deal;
import com.seisa.scc.persistence.ClosedMonths;
import com.seisa.scc.persistence.DealWriter;
import com.seisa.scc.persistence.SalespersonRepository;

import java.time.Clock;
import java.util.UUID;

/**
 * Adds deals: checks what was entered, gives it an id, and stores it.
 *
 * <p>The terminal and the API both call this class, so a deal has to pass the same
 * checks wherever it is entered.
 */
public final class DealService {
    private final DealWriter deals;
    private final DealCheck checks;

    /**
     * @param deals stores accepted deals
     * @param salespeople confirms that the salesperson exists
     * @param closedMonths knows which months no longer accept deals
     * @param clock supplies today's date
     */
    public DealService(
            DealWriter deals,
            SalespersonRepository salespeople,
            ClosedMonths closedMonths,
            Clock clock) {
        this.deals = deals;
        this.checks = DealCheck.chain(
                new ProductCheck(),
                new AmountCheck(),
                new CloseDateCheck(clock),
                new SalespersonExistsCheck(salespeople),
                new MonthOpenCheck(closedMonths));
    }

    /**
     * Checks and stores one deal.
     *
     * @return the stored deal, with its new id
     * @throws IllegalArgumentException when a value is wrong; nothing is stored
     * @throws com.seisa.scc.domain.MonthClosedException when the month of the deal is
     *         already closed; nothing is stored
     */
    public Deal add(NewDeal entered) {
        checks.check(entered);
        Deal deal = new Deal(
                "deal-" + UUID.randomUUID(),
                entered.salespersonId().strip(),
                entered.product().strip(),
                EntryRules.requireAmount("Amount", entered.amount()),
                entered.closeDate(),
                entered.newLogo());
        deals.add(deal);
        return deal;
    }
}
