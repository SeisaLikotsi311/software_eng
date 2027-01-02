package com.seisa.scc.calculation;

import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.Deal;
import com.seisa.scc.domain.MonthText;
import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.notify.StatementPublisher;
import com.seisa.scc.persistence.DealRepository;
import com.seisa.scc.persistence.SalespersonRepository;
import com.seisa.scc.persistence.StatementRepository;
import com.seisa.scc.plan.CommissionPlan;
import com.seisa.scc.plan.CommissionPlanFactory;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;

/**
 * Previews or closes one month for one salesperson. Closing means load, calculate, save,
 * then publish.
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
    private final Clock clock;

    /**
     * @param salespeople loads the person being paid
     * @param deals loads their deals for the month
     * @param statements stores the finished statement
     * @param plans creates the plan stored on the salesperson
     * @param calculator works out the payout
     * @param publisher announces the saved statement
     * @param clock supplies today's date, which decides whether a month has ended
     */
    public PayoutService(
            SalespersonRepository salespeople,
            DealRepository deals,
            StatementRepository statements,
            CommissionPlanFactory plans,
            CommissionCalculator calculator,
            StatementPublisher publisher,
            Clock clock) {
        this.salespeople = salespeople;
        this.deals = deals;
        this.statements = statements;
        this.plans = plans;
        this.calculator = calculator;
        this.publisher = publisher;
        this.clock = clock;
    }

    /**
     * Calculates a statement without saving it or telling anyone. It can be repeated
     * freely, for example to compare plans, and also works for a closed month.
     *
     * @return the statement as it would be if the month were closed now
     * @throws IllegalArgumentException when the salesperson does not exist or their
     *                                  stored plan code is unknown
     */
    public CommissionStatement preview(PayoutRequest request) {
        Salesperson salesperson = load(request.salespersonId());
        CommissionPlan plan = request.plan() != null
                ? request.plan()
                : plans.create(salesperson.planCode());
        List<Deal> closed =
                deals.findBySalespersonAndMonth(salesperson.id(), request.month());
        return calculator.calculate(
                salesperson, request.month(), closed, plan, request.bonuses());
    }

    /**
     * Closes the month: calculates, saves, and publishes. This works once for each
     * salesperson and month, once the month has ended: deals can still be added until
     * then, and a closed month refuses them. Saving rejects a second attempt before anything is
     * published, so notifiers only hear about a month once.
     *
     * @return the saved statement
     * @throws IllegalArgumentException when the month has not ended, the salesperson does
     *                                  not exist, or their stored plan code is unknown
     * @throws com.seisa.scc.domain.MonthClosedException when the month is already closed
     */
    public CommissionStatement closeMonth(PayoutRequest request) {
        if (!request.month().isBefore(YearMonth.now(clock))) {
            throw new IllegalArgumentException(MonthText.of(request.month())
                    + " has not ended yet, so it cannot be closed");
        }
        CommissionStatement statement = preview(request);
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
