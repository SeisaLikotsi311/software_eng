package com.seisa.scc.notify;

import com.seisa.scc.SampleData;
import com.seisa.scc.domain.CommissionStatement;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks that {@link StatementPublisher} reaches every notifier, and what the real ones print. */
class StatementPublisherTest {
    private final StatementPublisher publisher = new StatementPublisher();

    @Test
    void tellsEveryNotifierInSubscriptionOrder() {
        CommissionStatement statement = SampleData.statement();
        List<String> calls = new ArrayList<>();
        publisher.subscribe(received -> calls.add("first " + received.totalPayout()));
        publisher.subscribe(received -> calls.add("second " + received.totalPayout()));

        publisher.publish(statement);

        assertEquals(List.of("first 6340.00", "second 6340.00"), calls);
    }

    @Test
    void publishesWithoutNotifiers() {
        assertDoesNotThrow(() -> publisher.publish(SampleData.statement()));
    }

    @Test
    void payrollAndSalesManagerGetTheirOwnMessages() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(output);
        publisher.subscribe(new PayrollNotifier(out));
        publisher.subscribe(new SalesManagerNotifier(out));

        publisher.publish(SampleData.statement());

        assertEquals(
                List.of(
                        "[Payroll, simulated] Pay 6340.00 to Amina Dlamini (sp-amina) for 2026-12",
                        "[Sales manager, simulated] Amina Dlamini closed 4 deals worth 62000.00 in 2026-12"),
                output.toString().lines().toList());
    }
}
