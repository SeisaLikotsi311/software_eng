package com.seisa.scc.plan;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Creates the {@link CommissionPlan} that matches a plan code.
 *
 * <p>This is a Factory: callers pass a code such as {@code TIERED} and receive
 * the interface, so they never name a concrete plan class. It is the only place
 * that maps codes to classes. Adding a plan means writing the new class and
 * adding one entry here.
 */
public final class CommissionPlanFactory {
    /** One entry per plan, in the order the codes are offered to users. */
    private final Map<String, Supplier<CommissionPlan>> creators = new LinkedHashMap<>();

    /** Registers every plan the app knows about. */
    public CommissionPlanFactory() {
        creators.put(FlatCommissionPlan.CODE, FlatCommissionPlan::new);
        creators.put(TieredCommissionPlan.CODE, TieredCommissionPlan::new);
        creators.put(QuotaCommissionPlan.CODE, QuotaCommissionPlan::new);
    }

    /**
     * Returns every valid plan code, so a menu or web page can offer them without
     * keeping its own list.
     */
    public List<String> codes() {
        return List.copyOf(creators.keySet());
    }

    /**
     * Creates the plan for {@code planCode}.
     *
     * <p>Codes must match exactly, including case. An unknown code is rejected
     * instead of falling back to a default, because a typo in stored data would
     * otherwise pay someone under the wrong plan.
     *
     * @param planCode code stored on the salesperson: {@code FLAT},
     *                 {@code TIERED}, or {@code QUOTA}
     * @return the matching plan, never {@code null}
     * @throws IllegalArgumentException when the code is {@code null} or unknown
     */
    public CommissionPlan create(String planCode) {
        Supplier<CommissionPlan> creator = creators.get(planCode);
        if (creator == null) {
            throw new IllegalArgumentException("Unknown commission plan code: " + planCode);
        }
        return creator.get();
    }
}
