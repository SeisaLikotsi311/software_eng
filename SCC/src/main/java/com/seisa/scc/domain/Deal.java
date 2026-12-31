package com.seisa.scc.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One closed sale that can count toward a salesperson's monthly commission.
 *
 * <p>A deal is input data. It does not know which plan or bonus will use it.
 * {@code newLogo} is the flag the new-logo bonus looks for.
 *
 * @param id unique id, matching {@code deals.id}
 * @param salespersonId owner of the deal, matching {@code salespeople.id}
 * @param product what was sold
 * @param amount closed revenue for this deal
 * @param closeDate date the deal closed; the month filter uses this
 * @param newLogo {@code true} when the deal is a new customer
 */
public record Deal(
        String id,
        String salespersonId,
        String product,
        BigDecimal amount,
        LocalDate closeDate,
        boolean newLogo) {
}
