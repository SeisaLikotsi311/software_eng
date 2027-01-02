package com.seisa.scc.api;

import com.seisa.scc.bonus.Bonus;
import com.seisa.scc.bonus.BonusFactory;
import com.seisa.scc.calculation.PayoutService;
import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.plan.CommissionPlanFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Calculates statements for the frontend.
 *
 * <p>This is the web version of {@code ConsoleMenu}: it turns a request into a call
 * to {@link PayoutService} and returns the result. It contains no commission rules.
 */
@RestController
@RequestMapping("/api/statements")
class StatementController {
    private final PayoutService payouts;
    private final CommissionPlanFactory plans;
    private final BonusFactory bonuses;

    /**
     * @param payouts runs the calculation
     * @param plans turns the requested code into a plan
     * @param bonuses turns the requested codes into bonuses
     */
    StatementController(
            PayoutService payouts, CommissionPlanFactory plans, BonusFactory bonuses) {
        this.payouts = payouts;
        this.plans = plans;
        this.bonuses = bonuses;
    }

    /**
     * Handles {@code POST /api/statements}: calculates, saves, and returns one
     * statement. It is a POST, not a GET, because every call saves a new row.
     *
     * @return the saved statement, with status 201 Created
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CommissionStatement create(@RequestBody StatementRequest body) {
        StatementRequest request = body.validated();
        List<Bonus> chosen = bonuses.createAll(request.bonuses());

        if (request.planCode() == null) {
            return payouts.closeMonth(request.salespersonId(), request.month(), chosen);
        }
        return payouts.closeMonth(
                request.salespersonId(), request.month(), plans.create(request.planCode()), chosen);
    }
}
