package com.seisa.scc.calculation;

import com.seisa.scc.bonus.Bonus;
import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.Deal;
import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.notify.StatementPublisher;
import com.seisa.scc.persistence.DealRepository;
import com.seisa.scc.persistence.SalespersonRepository;
import com.seisa.scc.persistence.StatementRepository;
import com.seisa.scc.plan.CommissionPlan;
import com.seisa.scc.plan.CommissionPlanFactory;

import java.time.YearMonth;
import java.util.List;

/**
 * Closes one month for one salesperson: load, calculate, save, then publish.
 *
 * <p>Each step belongs to another class; this one only puts them in order. It
 * depends on the repository interfaces, so it does not know about Postgres
 * (Dependency Inversion).
 *
 * <p>Saving comes before publishing, so nobody is told about a payout that
 * failed to save.
 */
public final class PayoutService {
    private final SalespersonRepository salespeople;
    private final DealRepository deals;
    private final StatementRepository statements;
    private final CommissionPlanFactory plans;
    private final CommissionCalculator calculator;
    private final StatementPublisher publisher;

    /**
     * @param salespeople loads the person being paid
     * @param deals loads their deals for the month
     * @param statements stores the finished statement
     * @param plans creates the plan stored on the salesperson
     * @param calculator works out the payout
     * @param publisher announces the saved statement
     */
    public PayoutService(
            SalespersonRepository salespeople,
            DealRepository deals,
            StatementRepository statements,
            CommissionPlanFactory plans,
            CommissionCalculator calculator,
            StatementPublisher publisher) {
        this.salespeople = salespeople;
        this.deals = deals;
        this.statements = statements;
        this.plans = plans;
        this.calculator = calculator;
        this.publisher = publisher;
    }

    /**
     * Closes the month using the plan stored on the salesperson.
     *
     * @return the saved statement
     * @throws IllegalArgumentException when the salesperson does not exist or their
     *                                  stored plan code is unknown
     */
    public CommissionStatement closeMonth(
            String salespersonId, YearMonth month, List<Bonus> bonuses) {
        Salesperson salesperson = load(salespersonId);
        return close(salesperson, month, plans.create(salesperson.planCode()), bonuses);
    }

    /**
     * Closes the month using {@code plan} instead of the stored one. The plan
     * stored on the salesperson is not changed.
     *
     * @return the saved statement
     * @throws IllegalArgumentException when the salesperson does not exist
     */
    public CommissionStatement closeMonth(
            String salespersonId, YearMonth month, CommissionPlan plan, List<Bonus> bonuses) {
        return close(load(salespersonId), month, plan, bonuses);
    }

    /** Runs the steps shared by both ways of choosing a plan. */
    private CommissionStatement close(
            Salesperson salesperson, YearMonth month, CommissionPlan plan, List<Bonus> bonuses) {
        List<Deal> closed = deals.findBySalespersonAndMonth(salesperson.id(), month);
        CommissionStatement statement =
                calculator.calculate(salesperson, month, closed, plan, bonuses);
        statements.save(statement);
        publisher.publish(statement);
        return statement;
    }

    /** Loads the salesperson, or fails with a message that names the missing id. */
    private Salesperson load(String salespersonId) {
        return salespeople.findById(salespersonId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No salesperson with id " + salespersonId));
    }
}
