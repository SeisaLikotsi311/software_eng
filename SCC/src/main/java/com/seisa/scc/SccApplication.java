package com.seisa.scc;

import com.seisa.scc.calculation.CommissionCalculator;
import com.seisa.scc.calculation.PayoutService;
import com.seisa.scc.config.ConnectionFactory;
import com.seisa.scc.config.DatabaseSettings;
import com.seisa.scc.config.JdbcConnectionFactory;
import com.seisa.scc.console.ConsoleMenu;
import com.seisa.scc.console.StatementPrinter;
import com.seisa.scc.notify.PayrollNotifier;
import com.seisa.scc.notify.SalesManagerNotifier;
import com.seisa.scc.notify.StatementPublisher;
import com.seisa.scc.persistence.JdbcDealRepository;
import com.seisa.scc.persistence.JdbcSalespersonRepository;
import com.seisa.scc.persistence.JdbcStatementRepository;
import com.seisa.scc.plan.CommissionPlanFactory;

import java.time.YearMonth;

/**
 * Starts the Sales Commission Calculator.
 *
 * <p>This is the one place that creates the concrete classes and connects them.
 * Everything else receives what it needs from outside, mostly through its
 * constructor, which is how Dependency Inversion works in practice: only this
 * class knows that the data comes from Supabase.
 */
public final class SccApplication {
    /** Salesperson inserted by {@code db/seed.sql}. */
    private static final String SAMPLE_SALESPERSON_ID = "sp-amina";
    /** Month of the deals inserted by {@code db/seed.sql}. */
    private static final YearMonth SAMPLE_MONTH = YearMonth.of(2026, 12);

    private SccApplication() {
    }

    /** Connects the classes and shows the menu, if the database is configured. */
    public static void main(String[] args) {
        if (!DatabaseSettings.isConfigured()) {
            System.out.println("Set " + DatabaseSettings.ENV_URL
                    + " to start the Sales Commission Calculator.");
            return;
        }

        ConnectionFactory connections = new JdbcConnectionFactory();
        CommissionPlanFactory plans = new CommissionPlanFactory();
        JdbcStatementRepository statements = new JdbcStatementRepository(connections);
        PayoutService payouts = new PayoutService(
                new JdbcSalespersonRepository(connections),
                new JdbcDealRepository(connections),
                statements,
                plans,
                new CommissionCalculator(),
                createPublisher());

        new ConsoleMenu(System.in, System.out, payouts, plans, statements,
                SAMPLE_SALESPERSON_ID, SAMPLE_MONTH).run();
    }

    /** Subscribes the printer first, so the statement appears above the notifications. */
    private static StatementPublisher createPublisher() {
        StatementPublisher publisher = new StatementPublisher();
        publisher.subscribe(new StatementPrinter(System.out)::print);
        publisher.subscribe(new PayrollNotifier(System.out));
        publisher.subscribe(new SalesManagerNotifier(System.out));
        return publisher;
    }
}
