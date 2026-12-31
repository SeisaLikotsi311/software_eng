package com.seisa.scc.calculation;

import com.seisa.scc.bonus.Bonus;
import com.seisa.scc.bonus.NewLogoBonus;
import com.seisa.scc.bonus.TargetBonus;
import com.seisa.scc.domain.CommissionStatement;
import com.seisa.scc.domain.Deal;
import com.seisa.scc.domain.Salesperson;
import com.seisa.scc.plan.CommissionPlan;
import com.seisa.scc.plan.FlatCommissionPlan;
import com.seisa.scc.plan.QuotaCommissionPlan;
import com.seisa.scc.plan.TieredCommissionPlan;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks {@link CommissionCalculator} with the README's sample month: four deals
 * worth 62,000 against a quota of 50,000. No database is involved.
 */
class CommissionCalculatorTest {
    private static final YearMonth MONTH = YearMonth.of(2026, 12);
    private static final Salesperson AMINA =
            new Salesperson("sp-1", "Amina Dlamini", "TIERED", new BigDecimal("50000.00"));
    private static final List<Deal> DEALS = List.of(
            deal("d-1", "25000.00", true),
            deal("d-2", "18000.00", false),
            deal("d-3", "12000.00", false),
            deal("d-4", "7000.00", false));

    private final CommissionCalculator calculator = new CommissionCalculator();

    @Test
    void calculatesTheSampleMonthWithoutBonuses() {
        CommissionStatement statement = calculate(new TieredCommissionPlan(), List.of());

        assertEquals(
                new CommissionStatement(
                        "sp-1", "Amina Dlamini", "TIERED", MONTH, 4,
                        new BigDecimal("62000.00"), new BigDecimal("4840.00"),
                        new BigDecimal("0.00"), new BigDecimal("4840.00")),
                statement);
    }

    /** The same calculator works with every plan, which is the point of Strategy. */
    @Test
    void usesWhicheverPlanItIsGiven() {
        CommissionStatement flat = calculate(new FlatCommissionPlan(), List.of());
        CommissionStatement quota = calculate(new QuotaCommissionPlan(), List.of());

        assertEquals("FLAT", flat.planCode());
        assertEquals(new BigDecimal("3100.00"), flat.baseCommission());
        assertEquals("QUOTA", quota.planCode());
        assertEquals(new BigDecimal("6200.00"), quota.baseCommission());
    }

    /** Uses stand-in bonuses, so this tests the adding and not any real bonus rule. */
    @Test
    void addsEveryBonusToTheTotal() {
        Bonus first = (deals, revenue, quota) -> new BigDecimal("500.00");
        Bonus second = (deals, revenue, quota) -> new BigDecimal("1000.00");

        CommissionStatement statement =
                calculate(new TieredCommissionPlan(), List.of(first, second));

        assertEquals(new BigDecimal("1500.00"), statement.bonuses());
        assertEquals(new BigDecimal("6340.00"), statement.totalPayout());
    }

    /** One new-logo deal pays 500 and meeting the quota pays 1,000, as in the README. */
    @Test
    void matchesTheReadmeStatementWithBothBonuses() {
        CommissionStatement statement = calculate(
                new TieredCommissionPlan(), List.of(new NewLogoBonus(), new TargetBonus()));

        assertEquals(new BigDecimal("4840.00"), statement.baseCommission());
        assertEquals(new BigDecimal("1500.00"), statement.bonuses());
        assertEquals(new BigDecimal("6340.00"), statement.totalPayout());
    }

    /** The stand-in bonus checks its own inputs. */
    @Test
    void givesBonusesTheDealsRevenueAndQuota() {
        Bonus checksInputs = (deals, revenue, quota) -> {
            assertEquals(DEALS, deals);
            assertEquals(new BigDecimal("62000.00"), revenue);
            assertEquals(new BigDecimal("50000.00"), quota);
            return new BigDecimal("1.00");
        };

        CommissionStatement statement =
                calculate(new TieredCommissionPlan(), List.of(checksInputs));

        assertEquals(new BigDecimal("1.00"), statement.bonuses());
    }

    @Test
    void paysNothingForAMonthWithoutDeals() {
        CommissionStatement statement = calculator.calculate(
                AMINA, MONTH, List.of(), new TieredCommissionPlan(), List.of());

        assertEquals(0, statement.dealCount());
        assertEquals(new BigDecimal("0.00"), statement.revenue());
        assertEquals(new BigDecimal("0.00"), statement.totalPayout());
    }

    /** Calculates the sample month with the given plan and bonuses. */
    private CommissionStatement calculate(CommissionPlan plan, List<Bonus> bonuses) {
        return calculator.calculate(AMINA, MONTH, DEALS, plan, bonuses);
    }

    /** Creates one of Amina's deals; only the amount and new-logo flag vary. */
    private static Deal deal(String id, String amount, boolean newLogo) {
        return new Deal(id, "sp-1", "Product", new BigDecimal(amount),
                LocalDate.of(2026, 12, 10), newLogo);
    }
}
