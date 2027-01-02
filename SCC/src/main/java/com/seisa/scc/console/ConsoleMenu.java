package com.seisa.scc.console;

import com.seisa.scc.bonus.Bonus;
import com.seisa.scc.bonus.NewLogoBonus;
import com.seisa.scc.bonus.TargetBonus;
import com.seisa.scc.calculation.PayoutRequest;
import com.seisa.scc.calculation.PayoutService;
import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.MonthClosedException;
import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.persistence.DataAccessException;
import com.seisa.scc.persistence.SalespersonDirectory;
import com.seisa.scc.persistence.StatementHistory;
import com.seisa.scc.plan.CommissionPlan;
import com.seisa.scc.plan.CommissionPlanFactory;

import java.io.PrintStream;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The terminal version of the app. It offers everything the web page does.
 *
 * <p>The menu reads choices, remembers them between runs, and passes the work to other
 * classes. It prints previews itself. When a month is closed, a subscriber of
 * {@link com.seisa.scc.notify.StatementPublisher} prints the final statement.
 */
public final class ConsoleMenu {
    private final ConsoleInput input;
    private final PrintStream out;
    private final PayoutService payouts;
    private final CommissionPlanFactory plans;
    private final SalespersonDirectory directory;
    private final StatementHistory history;
    private final EntryForms forms;
    private final StatementPrinter printer;
    private final HistoryPrinter historyPrinter;

    private final Bonus newLogoBonus = new NewLogoBonus();
    private final Bonus targetBonus = new TargetBonus();

    /** Who to calculate for, or {@code null} when nobody could be loaded yet. */
    private Salesperson salesperson;
    private YearMonth month;
    /** Plan picked in the menu, or {@code null} to use the salesperson's own plan. */
    private CommissionPlan chosenPlan;
    /** Bonuses that are switched on, in the order they were switched on. */
    private final List<Bonus> activeBonuses = new ArrayList<>();

    /**
     * @param input reads choices
     * @param out where the menu is printed
     * @param payouts runs the calculation
     * @param plans turns a typed code into a plan
     * @param directory lists the salespeople to choose from
     * @param history reads saved statements
     * @param forms adds salespeople and deals
     * @param printer prints previews
     * @param month month selected when the menu opens
     */
    public ConsoleMenu(
            ConsoleInput input,
            PrintStream out,
            PayoutService payouts,
            CommissionPlanFactory plans,
            SalespersonDirectory directory,
            StatementHistory history,
            EntryForms forms,
            StatementPrinter printer,
            YearMonth month) {
        this.input = input;
        this.out = out;
        this.payouts = payouts;
        this.plans = plans;
        this.directory = directory;
        this.history = history;
        this.forms = forms;
        this.printer = printer;
        this.historyPrinter = new HistoryPrinter(out, ZoneId.systemDefault());
        this.month = month;
    }

    /** Selects the first salesperson, then shows the menu until the user exits. */
    public void run() {
        attempt(this::selectFirstSalesperson);
        try {
            while (true) {
                printMenu();
                String choice = input.ask("Choose an option: ");
                if (choice.equals("0")) {
                    break;
                }
                out.println();
                attempt(() -> handle(choice));
            }
        } catch (InputEndedException e) {
            out.println();
        }
        out.println("Goodbye.");
    }

    /** Prints the options with the current settings. Exit is 0, so new options never move it. */
    private void printMenu() {
        out.println();
        out.println("Sales Commission Calculator");
        out.println(" 1. Quick preview (own plan, both bonuses)");
        out.println(" 2. Choose plan (" + String.join(", ", plans.codes())
                + ") [" + planLabel() + "]");
        out.println(" 3. Toggle new-logo bonus [" + onOff(newLogoBonus) + "]");
        out.println(" 4. Toggle target bonus [" + onOff(targetBonus) + "]");
        out.println(" 5. Preview statement");
        out.println(" 6. Show saved statements");
        out.println(" 7. Choose salesperson ["
                + (salesperson == null ? "none" : salesperson.name()) + "]");
        out.println(" 8. Choose month [" + month + "]");
        out.println(" 9. Add a salesperson");
        out.println("10. Add a deal");
        out.println("11. Close month (save the final statement)");
        out.println(" 0. Exit");
    }

    /** Carries out one menu choice other than exit. */
    private void handle(String choice) {
        switch (choice) {
            case "1" -> preview(null, List.of(newLogoBonus, targetBonus));
            case "2" -> choosePlan();
            case "3" -> toggle(newLogoBonus);
            case "4" -> toggle(targetBonus);
            case "5" -> preview(chosenPlan, List.copyOf(activeBonuses));
            case "6" -> historyPrinter.print(history.findLatest(StatementHistory.SCREEN_LIMIT));
            case "7" -> chooseSalesperson();
            case "8" -> month = input.ask("Month (YYYY-MM, blank to cancel): ",
                    YearMonth::parse, "Enter a month such as 2026-12.");
            case "9" -> salesperson = forms.addSalesperson();
            case "10" -> forms.addDeal(selectedSalesperson());
            case "11" -> closeMonth();
            default -> out.println("Enter a number from 0 to 11.");
        }
    }

    /**
     * Runs an action and explains any failure, so the menu stays open. The cause of a
     * database error is not printed because it can contain the connection URL.
     */
    private void attempt(Runnable action) {
        try {
            action.run();
        } catch (EntryCancelledException e) {
            out.println("Cancelled.");
        } catch (DataAccessException e) {
            out.println(e.getMessage() + ". Check the database connection and tables.");
        } catch (IllegalArgumentException | MonthClosedException e) {
            out.println(e.getMessage());
        }
    }

    /** Selects the first person by name, as the web page does, or nobody if there are none. */
    private void selectFirstSalesperson() {
        salesperson = directory.findAll().stream().findFirst().orElse(null);
    }

    /**
     * Returns the selected salesperson. If loading them failed earlier, tries again.
     *
     * @throws IllegalArgumentException when there is nobody to select
     */
    private Salesperson selectedSalesperson() {
        if (salesperson == null) {
            selectFirstSalesperson();
        }
        if (salesperson == null) {
            throw new IllegalArgumentException(
                    "There are no salespeople yet. Add one with option 9.");
        }
        return salesperson;
    }

    /** Lists everyone with a number and asks for one. */
    private void chooseSalesperson() {
        selectedSalesperson();
        List<Salesperson> people = directory.findAll();
        for (int i = 0; i < people.size(); i++) {
            Salesperson person = people.get(i);
            out.printf("%3d. %s (plan %s, quota %s)%n", i + 1, person.name(),
                    person.planCode(), person.monthlyQuota().toPlainString());
        }
        salesperson = input.ask("Number (blank to cancel): ",
                answer -> numbered(people, answer),
                "Enter a number from 1 to " + people.size() + ".");
    }

    /** Converts a typed number, starting at 1, to the person on that line. */
    private static Salesperson numbered(List<Salesperson> people, String answer) {
        int number = Integer.parseInt(answer);
        if (number < 1 || number > people.size()) {
            throw new IllegalArgumentException(answer);
        }
        return people.get(number - 1);
    }

    /**
     * Asks for a plan code in any case, where blank means the salesperson's own plan.
     * An unknown code leaves the current choice alone. The factory decides which codes
     * are valid, so they are not listed here.
     */
    private void choosePlan() {
        String code = input.ask("Plan code (blank for own plan): ");
        chosenPlan = code.isEmpty() ? null : plans.create(code.toUpperCase(Locale.ROOT));
    }

    /** Switches a bonus off when it is on, and on when it is off. */
    private void toggle(Bonus bonus) {
        if (!activeBonuses.remove(bonus)) {
            activeBonuses.add(bonus);
        }
    }

    /**
     * Calculates and prints a statement without saving it.
     *
     * @param plan plan to use, or {@code null} for the salesperson's own plan
     * @param bonuses bonuses to apply
     * @return the request that was previewed, so it can also be closed
     */
    private PayoutRequest preview(CommissionPlan plan, List<Bonus> bonuses) {
        PayoutRequest request =
                new PayoutRequest(selectedSalesperson().id(), month, plan, bonuses);
        CommissionStatement statement = payouts.preview(request);
        out.println("Preview, not saved");
        printer.print(statement);
        return request;
    }

    /**
     * Shows a preview and closes the month if the user agrees. It asks first because
     * closing cannot be undone. The final statement is printed by a subscriber.
     */
    private void closeMonth() {
        PayoutRequest request = preview(chosenPlan, List.copyOf(activeBonuses));
        out.println();
        out.println("Closing makes this statement final and saves it. "
                + "It can only be done once.");
        if (!input.askYesOrNo("Close " + month + " for " + salesperson.name() + "? (y/n): ")) {
            out.println("The month was not closed.");
            return;
        }
        out.println();
        payouts.closeMonth(request);
        out.println(month + " is now closed for " + salesperson.name() + ".");
    }

    /** Describes the plan the next calculation will use. */
    private String planLabel() {
        if (chosenPlan != null) {
            return chosenPlan.code();
        }
        return salesperson == null ? "own plan" : "own plan, " + salesperson.planCode();
    }

    /** Describes whether a bonus is switched on. */
    private String onOff(Bonus bonus) {
        return activeBonuses.contains(bonus) ? "on" : "off";
    }
}
