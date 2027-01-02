package com.seisa.scc;

import com.seisa.scc.auth.Account;
import com.seisa.scc.auth.AccountSettings;
import com.seisa.scc.auth.LoginService;
import com.seisa.scc.auth.PasswordHasher;
import com.seisa.scc.calculation.CommissionCalculator;
import com.seisa.scc.calculation.PayoutService;
import com.seisa.scc.config.ConnectionFactory;
import com.seisa.scc.config.DatabaseSettings;
import com.seisa.scc.config.JdbcConnectionFactory;
import com.seisa.scc.console.ConsoleInput;
import com.seisa.scc.console.ConsoleMenu;
import com.seisa.scc.console.EntryForms;
import com.seisa.scc.console.LoginPrompt;
import com.seisa.scc.console.StatementPrinter;
import com.seisa.scc.entry.DealService;
import com.seisa.scc.entry.SalespersonService;
import com.seisa.scc.notify.PayrollNotifier;
import com.seisa.scc.notify.SalesManagerNotifier;
import com.seisa.scc.notify.StatementPublisher;
import com.seisa.scc.persistence.JdbcDealRepository;
import com.seisa.scc.persistence.JdbcSalespersonRepository;
import com.seisa.scc.persistence.JdbcStatementRepository;
import com.seisa.scc.plan.CommissionPlanFactory;

import java.io.Console;
import java.time.Clock;
import java.time.YearMonth;
import java.util.Optional;
import java.util.function.Function;

/**
 * Starts the Sales Commission Calculator.
 *
 * <p>This is the one place that creates the concrete classes and connects them.
 * Everything else receives what it needs from outside, mostly through its
 * constructor, which is how Dependency Inversion works in practice: only this
 * class knows that the data comes from Supabase.
 */
public final class SccApplication {
    /** Month selected at the start: the one with the deals from {@code db/seed.sql}. */
    private static final YearMonth SAMPLE_MONTH = YearMonth.of(2026, 12);

    private SccApplication() {
    }

    /** Asks for the login, then connects the classes and shows the menu. */
    public static void main(String[] args) {
        if (!DatabaseSettings.isConfigured()) {
            System.out.println("Set " + DatabaseSettings.ENV_URL
                    + " to start the Sales Commission Calculator.");
            return;
        }
        Optional<Account> account = AccountSettings.load();
        if (account.isEmpty()) {
            System.out.println(AccountSettings.MISSING_MESSAGE);
            return;
        }

        ConsoleInput input = new ConsoleInput(System.in, System.out);
        LoginPrompt login = new LoginPrompt(input, System.out,
                new LoginService(account.get(), new PasswordHasher()), passwordReader(input));
        if (login.logIn()) {
            createMenu(input).run();
        }
    }

    /** Hides the password while it is typed, when there is a real terminal. */
    private static Function<String, char[]> passwordReader(ConsoleInput input) {
        Console console = System.console();
        if (console == null || !console.isTerminal()) {
            return input::askVisiblePassword;
        }
        return prompt -> console.readPassword("%s", prompt);
    }

    /** Creates the classes the menu needs and connects them. */
    private static ConsoleMenu createMenu(ConsoleInput input) {
        Clock clock = Clock.systemDefaultZone();
        ConnectionFactory connections = new JdbcConnectionFactory();
        CommissionPlanFactory plans = new CommissionPlanFactory();
        JdbcSalespersonRepository salespeople = new JdbcSalespersonRepository(connections);
        JdbcDealRepository deals = new JdbcDealRepository(connections);
        JdbcStatementRepository statements = new JdbcStatementRepository(connections);
        PayoutService payouts = new PayoutService(
                salespeople,
                deals,
                statements,
                plans,
                new CommissionCalculator(),
                createPublisher(),
                clock);

        EntryForms forms = new EntryForms(
                input,
                System.out,
                new SalespersonService(salespeople, plans),
                new DealService(deals, salespeople, statements, clock),
                plans);
        return new ConsoleMenu(input, System.out, payouts, plans, salespeople, statements,
                forms, new StatementPrinter(System.out), SAMPLE_MONTH);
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
