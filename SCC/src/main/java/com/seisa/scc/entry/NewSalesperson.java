package com.seisa.scc.entry;

import java.math.BigDecimal;

/**
 * What a user enters to add a salesperson. The values are not checked yet, and there
 * is no id until {@link SalespersonService} accepts them.
 *
 * @param name display name
 * @param planCode commission plan that applies to them, such as {@code TIERED}
 * @param monthlyQuota revenue target for each month
 */
public record NewSalesperson(String name, String planCode, BigDecimal monthlyQuota) {
}
