package com.seisa.scc.console;

import com.seisa.scc.domain.Deal;
import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.entry.DealService;
import com.seisa.scc.entry.NewDeal;
import com.seisa.scc.entry.NewSalesperson;
import com.seisa.scc.entry.SalespersonService;
import com.seisa.scc.plan.CommissionPlanFactory;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.function.Function;

/**
 * The terminal forms for adding a salesperson or a deal.
 *
 * <p>This class only asks the questions. The services decide whether the answers are
 * acceptable, so the rules match the web page exactly.
 */
public final class EntryForms {
    private final ConsoleInput input;
    private final PrintStream out;
    private final SalespersonService salespeople;
    private final DealService deals;
    private final CommissionPlanFactory plans;

    /**
     * @param input reads the answers
     * @param out where results are printed
     * @param salespeople checks and stores a salesperson
     * @param deals checks and stores a deal
     * @param plans knows the valid plan codes
     */
    public EntryForms(
            ConsoleInput input,
            PrintStream out,
            SalespersonService salespeople,
            DealService deals,
            CommissionPlanFactory plans) {
        this.input = input;
        this.out = out;
        this.salespeople = salespeople;
        this.deals = deals;
        this.plans = plans;
    }

    /**
     * Asks for a salesperson's details and stores them.
     *
     * @return the stored salesperson
     */
    Salesperson addSalesperson() {
        out.println("Leave an answer blank to cancel.");
        String codes = String.join(", ", plans.codes());
        String name = input.ask("Name: ", Function.identity(), "");
        String planCode = input.ask("Plan (" + codes + "): ",
                answer -> plans.create(answer.toUpperCase(Locale.ROOT)).code(),
                "Enter one of: " + codes);
        BigDecimal quota = askAmount("Monthly quota: ");

        Salesperson added = salespeople.add(new NewSalesperson(name, planCode, quota));
        out.println("Added " + added.name() + ".");
        return added;
    }

    /** Asks for a deal's details and stores it for {@code salesperson}. */
    void addDeal(Salesperson salesperson) {
        out.println("Adding a deal for " + salesperson.name()
                + ". Leave an answer blank to cancel.");
        String product = input.ask("Product: ", Function.identity(), "");
        BigDecimal amount = askAmount("Amount: ");
        LocalDate closeDate = input.ask("Close date (YYYY-MM-DD): ", LocalDate::parse,
                "Enter a date such as 2026-12-31.");
        boolean newLogo = input.askYesOrNo("New customer? (y/n): ");

        Deal added = deals.add(
                new NewDeal(salesperson.id(), product, amount, closeDate, newLogo));
        out.println("Added " + added.product() + ", " + added.amount().toPlainString()
                + ", for " + salesperson.name() + ".");
    }

    /** Asks for a number. The services check its size and decimals. */
    private BigDecimal askAmount(String prompt) {
        return input.ask(prompt, BigDecimal::new, "Enter a number such as 2500.00.");
    }
}
