package com.seisa.scc.console;

import com.seisa.scc.SampleData;
import com.seisa.scc.domain.SavedStatement;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks the table printed by {@link HistoryPrinter}. */
class HistoryPrinterTest {
    /** The time is stored in UTC and shown in the given zone, two hours later here. */
    @Test
    void printsOneLinePerStatementInLocalTime() {
        List<String> lines = print(List.of(new SavedStatement(
                1, Instant.parse("2027-01-02T10:15:00Z"), SampleData.statement())));

        assertEquals(List.of(
                "Saved             Salesperson           Month    Plan    "
                        + "          Base       Bonuses  Total payout",
                "2027-01-02 12:15  Amina Dlamini         2026-12  TIERED  "
                        + "       4840.00       1500.00       6340.00"), lines);
    }

    @Test
    void explainsAnEmptyHistory() {
        assertEquals(List.of("No statements have been saved yet."), print(List.of()));
    }

    /** Prints the history and returns the lines. */
    private static List<String> print(List<SavedStatement> history) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        new HistoryPrinter(new PrintStream(output), ZoneId.of("Africa/Johannesburg")).print(history);
        return output.toString().lines().toList();
    }
}
