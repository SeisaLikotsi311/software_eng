package com.seisa.scc.entry;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * What a user enters to add a deal. The values are not checked yet, and there is no id
 * until {@link DealService} accepts them.
 *
 * @param salespersonId who closed the deal
 * @param product what was sold
 * @param amount revenue from the deal
 * @param closeDate date the deal closed; decides which month it counts toward
 * @param newLogo {@code true} when the customer is new
 */
public record NewDeal(
        String salespersonId,
        String product,
        BigDecimal amount,
        LocalDate closeDate,
        boolean newLogo) {
}
