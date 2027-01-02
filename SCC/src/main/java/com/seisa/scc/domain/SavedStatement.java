package com.seisa.scc.domain;

import java.time.Instant;

/**
 * A statement that is stored in the database.
 *
 * <p>The id and time only exist once a statement is saved, so they are kept here
 * instead of adding empty fields to {@link CommissionStatement}.
 *
 * @param id unique id, matching {@code commission_statements.id}
 * @param createdAt when the statement was saved
 * @param statement the payout as it was calculated at that time
 */
public record SavedStatement(long id, Instant createdAt, CommissionStatement statement) {
}
