package com.seisa.scc.notify;

import com.seisa.scc.domain.CommissionStatement;

import java.util.ArrayList;
import java.util.List;

/**
 * Tells every subscribed {@link Notifier} about a calculated statement.
 *
 * <p>This is the subject in the Observer pattern, and the notifiers are the
 * observers. The publisher does not know who is listening or what they do, so a
 * new channel only needs a new notifier and a call to {@link #subscribe}.
 */
public final class StatementPublisher {
    private final List<Notifier> notifiers = new ArrayList<>();

    /** Adds a notifier. Notifiers are told in the order they subscribed. */
    public void subscribe(Notifier notifier) {
        notifiers.add(notifier);
    }

    /** Passes {@code statement} to every subscribed notifier. */
    public void publish(CommissionStatement statement) {
        for (Notifier notifier : notifiers) {
            notifier.notifyCalculated(statement);
        }
    }
}
