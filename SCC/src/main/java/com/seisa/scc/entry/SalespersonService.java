package com.seisa.scc.entry;

import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.persistence.SalespersonWriter;
import com.seisa.scc.plan.CommissionPlanFactory;

import java.util.UUID;

/**
 * Adds salespeople: checks what was entered, gives it an id, and stores it.
 *
 * <p>Three simple rules do not need a chain like the one in {@link DealService}.
 */
public final class SalespersonService {
    private final SalespersonWriter salespeople;
    private final CommissionPlanFactory plans;

    /**
     * @param salespeople stores accepted salespeople
     * @param plans knows which plan codes are valid
     */
    public SalespersonService(SalespersonWriter salespeople, CommissionPlanFactory plans) {
        this.salespeople = salespeople;
        this.plans = plans;
    }

    /**
     * Checks and stores one salesperson. The quota must be above zero, because any
     * revenue would meet a quota of zero and earn the highest rate. Names may repeat,
     * since two people can share one.
     *
     * @return the stored salesperson, with their new id
     * @throws IllegalArgumentException when a value is not acceptable; nothing is stored
     */
    public Salesperson add(NewSalesperson entered) {
        Salesperson salesperson = new Salesperson(
                "sp-" + UUID.randomUUID(),
                EntryRules.requireText("Name", entered.name()),
                plans.create(entered.planCode()).code(),
                EntryRules.requireAmount("Monthly quota", entered.monthlyQuota()));
        salespeople.add(salesperson);
        return salesperson;
    }
}
