package com.seisa.scc.console;

import com.seisa.scc.bonus.Bonus;
import com.seisa.scc.bonus.NewLogoBonus;
import com.seisa.scc.bonus.TargetBonus;
import com.seisa.scc.calculation.PayoutService;
import com.seisa.scc.persistence.DataAccessException;
import com.seisa.scc.persistence.StatementHistory;
import com.seisa.scc.plan.CommissionPlan;
import com.seisa.scc.plan.CommissionPlanFactory;

import java.io.InputStream;
import java.io.PrintStream;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Lets the user choose a plan and bonuses, run the calculation, and see earlier
 * statements.
 *
 * <p>The menu reads choices and remembers them between runs. The work is done by
 * {@link PayoutService}. The statement is printed by a subscriber of
 * {@link com.seisa.scc.notify.StatementPublisher}, not by this class.
 */
public final class ConsoleMenu {
    /** How many saved statements to show, so they fit on one screen. */
    private static final int HISTORY_LIMIT = 10;

    private final Scanner in;
    private final PrintStream out;
    private final PayoutService payouts;
    private final CommissionPlanFactory plans;
    private final StatementHistory history;
    private final HistoryPrinter historyPrinter;
    private final String salespersonId;
    private final YearMonth month;

    private final Bonus newLogoBonus = new NewLogoBonus();
    private final Bonus targetBonus = new TargetBonus();

    /** Plan picked in the menu, or {@code null} to use the salesperson's own plan. */
    private CommissionPlan chosenPlan;
    /** Bonuses that are switched on, in the order they were switched on. */
    private final List<Bonus> activeBonuses = new ArrayList<>();

    /**
     * @param in where choices are read from
     * @param out where the menu is printed
     * @param payouts runs the calculation
     * @param plans turns a typed code into a plan
     * @param history reads saved statements
     * @param salespersonId who the menu calculates for
     * @param month which month the menu calculates
     */
    public ConsoleMenu(
            InputStream in,
            PrintStream out,
            PayoutService payouts,
            CommissionPlanFactory plans,
            StatementHistory history,
            String salespersonId,
            YearMonth month) {
        this.in = new Scanner(in);
        this.out = out;
        this.payouts = payouts;
        this.plans = plans;
        this.history = history;
        this.historyPrinter = new HistoryPrinter(out, ZoneId.systemDefault());
        this.salespersonId = salespersonId;
        this.month = month;
    }

    /** Shows the menu until the user exits or the input ends. */
    public void run() {
        while (true) {
            printMenu();
            String choice = ask("Choose an option: ");
            if (choice == null || choice.equals("7")) {
                out.println("Goodbye.");
                return;
            }
            handle(choice);
        }
    }

    /** Prints the options, including the current plan and bonus settings. */
    private void printMenu() {
        out.println();
        out.println("Sales Commission Calculator");
        out.println("1. Run sample month (own plan, both bonuses)");
        out.println("2. Choose plan (" + String.join(", ", plans.codes())
                + ") [" + planLabel() + "]");
        out.println("3. Toggle new-logo bonus [" + onOff(newLogoBonus) + "]");
        out.println("4. Toggle target bonus [" + onOff(targetBonus) + "]");
        out.println("5. Calculate and print statement");
        out.println("6. Show saved statements");
        out.println("7. Exit");
    }

    /** Carries out one menu choice other than exit. */
    private void handle(String choice) {
        switch (choice) {
            case "1" -> calculate(null, List.of(newLogoBonus, targetBonus));
            case "2" -> choosePlan();
            case "3" -> toggle(newLogoBonus);
            case "4" -> toggle(targetBonus);
            case "5" -> calculate(chosenPlan, List.copyOf(activeBonuses));
            case "6" -> showHistory();
            default -> out.println("Enter a number from 1 to 7.");
        }
    }

    /**
     * Asks for a plan code in any case. An unknown code leaves the current choice
     * alone. The factory decides which codes are valid, so they are not listed here.
     */
    private void choosePlan() {
        String code = ask("Plan code: ");
        if (code == null) {
            return;
        }
        try {
            chosenPlan = plans.create(code.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            out.println(e.getMessage());
        }
    }

    /** Switches a bonus off when it is on, and on when it is off. */
    private void toggle(Bonus bonus) {
        if (!activeBonuses.remove(bonus)) {
            activeBonuses.add(bonus);
        }
    }

    /**
     * Runs the calculation and returns to the menu if it fails.
     *
     * @param plan plan to use, or {@code null} for the salesperson's own plan
     * @param bonuses bonuses to apply
     */
    private void calculate(CommissionPlan plan, List<Bonus> bonuses) {
        out.println();
        try {
            if (plan == null) {
                payouts.closeMonth(salespersonId, month, bonuses);
            } else {
                payouts.closeMonth(salespersonId, month, plan, bonuses);
            }
        } catch (DataAccessException e) {
            printDatabaseError(e);
        } catch (IllegalArgumentException e) {
            out.println(e.getMessage());
        }
    }

    /** Prints the latest saved statements, or a message when they cannot be loaded. */
    private void showHistory() {
        out.println();
        try {
            historyPrinter.print(history.findLatest(HISTORY_LIMIT));
        } catch (DataAccessException e) {
            printDatabaseError(e);
        }
    }

    /**
     * Explains a database failure. The underlying error is not printed because it can
     * contain the connection URL.
     */
    private void printDatabaseError(DataAccessException error) {
        out.println(error.getMessage() + ". Check the database connection and tables.");
    }

    /** Prints a prompt and returns the trimmed answer, or {@code null} at end of input. */
    private String ask(String prompt) {
        out.print(prompt);
        out.flush();
        return in.hasNextLine() ? in.nextLine().trim() : null;
    }

    /** Describes the plan the next calculation will use. */
    private String planLabel() {
        return chosenPlan == null ? "own plan" : chosenPlan.code();
    }

    /** Describes whether a bonus is switched on. */
    private String onOff(Bonus bonus) {
        return activeBonuses.contains(bonus) ? "on" : "off";
    }
}
