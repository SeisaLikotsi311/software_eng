package com.seisa.scc.console;

import com.seisa.scc.SampleData;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertLinesMatch;

/** Checks that {@link StatementPrinter} prints the layout shown in the README. */
class StatementPrinterTest {
    @Test
    void printsTheReadmeExample() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        new StatementPrinter(new PrintStream(output)).print(SampleData.statement());

        assertLinesMatch("""
                Salesperson : Amina Dlamini
                Plan        : TIERED
                Month       : 2026-12
                Deals       : 4
                Revenue     : 62000.00
                Base        : 4840.00
                Bonuses     : 1500.00
                Total payout: 6340.00
                """.lines().toList(), output.toString().lines().toList());
    }
}
