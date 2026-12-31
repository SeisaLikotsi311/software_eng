package com.seisa.scc.plan;

/**
 * Creates the {@link CommissionPlan} that matches a plan code.
 *
 * <p>This is a Factory: callers pass a code such as {@code TIERED} and receive
 * the interface, so they never name a concrete plan class. It is the only place
 * that maps codes to classes. Adding a plan means writing the new class and
 * adding one entry here.
 */
public final class CommissionPlanFactory {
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
        return switch (planCode) {
            case FlatCommissionPlan.CODE -> new FlatCommissionPlan();
            case TieredCommissionPlan.CODE -> new TieredCommissionPlan();
            case QuotaCommissionPlan.CODE -> new QuotaCommissionPlan();
            case null, default -> throw new IllegalArgumentException(
                    "Unknown commission plan code: " + planCode);
        };
    }
}
