package com.seisa.scc.api;

import com.seisa.scc.bonus.BonusFactory;
import com.seisa.scc.calculation.PayoutRequest;
import com.seisa.scc.calculation.PayoutService;
import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.SavedStatement;
import com.seisa.scc.persistence.StatementHistory;
import com.seisa.scc.plan.CommissionPlanFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Previews statements, closes months, and lists the saved statements for the frontend.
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
    private final StatementHistory history;

    /**
     * @param payouts runs the calculation
     * @param plans turns the requested code into a plan
     * @param bonuses turns the requested codes into bonuses
     * @param history reads saved statements
     */
    StatementController(
            PayoutService payouts,
            CommissionPlanFactory plans,
            BonusFactory bonuses,
            StatementHistory history) {
        this.payouts = payouts;
        this.plans = plans;
        this.bonuses = bonuses;
        this.history = history;
    }

    /**
     * Handles {@code GET /api/statements}: the 50 most recently saved statements,
     * newest first.
     */
    @GetMapping
    List<SavedStatement> latest() {
        return history.findLatest(StatementHistory.SCREEN_LIMIT);
    }

    /**
     * Handles {@code POST /api/statements/preview}: calculates without saving. It is a
     * POST only because the choices are sent as JSON; it changes nothing.
     */
    @PostMapping("/preview")
    CommissionStatement preview(@RequestBody StatementRequest body) {
        return payouts.preview(toPayoutRequest(body));
    }

    /**
     * Handles {@code POST /api/statements}: closes the month, which saves the statement
     * and tells payroll. A second attempt is answered with 409 Conflict.
     *
     * @return the saved statement, with status 201 Created
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CommissionStatement close(@RequestBody StatementRequest body) {
        return payouts.closeMonth(toPayoutRequest(body));
    }

    /** Checks the JSON request and turns its codes into a plan and bonuses. */
    private PayoutRequest toPayoutRequest(StatementRequest body) {
        StatementRequest request = body.validated();
        return new PayoutRequest(
                request.salespersonId(),
                request.month(),
                request.planCode() == null ? null : plans.create(request.planCode()),
                bonuses.createAll(request.bonuses()));
    }
}
