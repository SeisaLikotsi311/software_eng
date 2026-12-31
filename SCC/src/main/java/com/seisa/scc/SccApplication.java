package com.seisa.scc;

import com.seisa.scc.config.DatabaseSettings;

/**
 * Starts the Sales Commission Calculator.
 *
 * <p>Right now this only checks that the database URL is available. The console
 * menu, calculation, and database reads will be wired in here as those pieces
 * are built.
 */
public final class SccApplication {
    private SccApplication() {
    }

    public static void main(String[] args) {
        System.out.println("Sales Commission Calculator");
        System.out.println("Database configured: " + DatabaseSettings.isConfigured());
    }
}
