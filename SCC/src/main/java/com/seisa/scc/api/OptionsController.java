package com.seisa.scc.api;

import com.seisa.scc.bonus.BonusFactory;
import com.seisa.scc.plan.CommissionPlanFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Lists the plans and bonuses a user can choose from.
 *
 * <p>The frontend fills its form from these endpoints, so a new plan or bonus
 * appears there without changing the frontend. Nothing here changes any data.
 */
@RestController
@RequestMapping("/api")
class OptionsController {
    private final CommissionPlanFactory plans;
    private final BonusFactory bonuses;

    /**
     * @param plans knows the valid plan codes
     * @param bonuses knows the valid bonus codes
     */
    OptionsController(CommissionPlanFactory plans, BonusFactory bonuses) {
        this.plans = plans;
        this.bonuses = bonuses;
    }

    /** Handles {@code GET /api/plans}: the valid plan codes. */
    @GetMapping("/plans")
    List<String> plans() {
        return plans.codes();
    }

    /** Handles {@code GET /api/bonuses}: the valid bonus codes. */
    @GetMapping("/bonuses")
    List<String> bonuses() {
        return bonuses.codes();
    }
}
