package com.seisa.scc.domain;

import java.math.BigDecimal;

/**
 * A salesperson paid for one month of closed deals.
 *
 * <p>This type only holds who the person is, which plan applies, and the monthly
 * quota. It does not calculate commission. The plan code ({@code FLAT},
 * {@code TIERED}, or {@code QUOTA}) is used later to choose a
 * {@link com.seisa.scc.plan.CommissionPlan}.
 *
 * @param id unique id, matching {@code salespeople.id}
 * @param name display name printed on the statement
 * @param planCode which commission rule applies this month
 * @param monthlyQuota revenue target for quota and target-bonus rules
 */
public record Salesperson(String id, String name, String planCode, BigDecimal monthlyQuota) {
}
