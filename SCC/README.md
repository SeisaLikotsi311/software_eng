# Sales Commission Calculator

Console Java app that calculates a salesperson's monthly commission and prints a payout statement.

This is project 1 in `software_eng`. The goal is to apply SOLID principles and a small set of design patterns in working code over 2–3 days.

## Idea

A sales manager needs a simple way to close the month:

1. Load a salesperson and their deals.
2. Choose the commission plan that applies to that person.
3. Calculate base commission.
4. Optionally add a bonus.
5. Print a statement and notify interested parties.

The rules change more often than the rest of the app. A new plan, bonus, or notification channel should be a new class, with checkout-style calculation code left alone.

## Scope

In scope:

- Console interaction
- In-memory sample data
- One salesperson run at a time
- Three commission plans
- Optional bonuses
- Printed payout statement
- Simple notifications after calculation

Out of scope for this first version:

- Database or file persistence
- Web UI
- Real payroll or email integration
- Multi-currency
- Commission splits across several people
- Authentication

Java 25 and Maven are available locally. The app should stay a small Maven console project.

## Domain

| Concept | Meaning |
| --- | --- |
| `Salesperson` | Person being paid: id, name, plan code, monthly quota |
| `Deal` | Closed sale: id, product, amount, close date, new-logo flag |
| `CommissionPlan` | Rule that turns deals into base commission |
| `Bonus` | Extra amount added after base commission |
| `CommissionStatement` | Final result: deals, base pay, bonuses, total, notes |
| `CommissionCalculator` | Orchestrates calculation for one salesperson and one month |

Sample month for development:

- Salesperson: `Amina Dlamini`, plan `TIERED`, quota `50000`
- Deals: a mix of amounts, including at least one new-logo deal
- Month total should be high enough to exercise at least two tiers

## Commission plans

**Flat**

- Pays a fixed percentage of total closed revenue.
- Default rate: `5%`.

**Tiered**

- `5%` on revenue up to `20,000`
- `8%` on revenue from `20,000` to `50,000`
- `12%` on revenue above `50,000`

**Quota**

- If monthly revenue is below quota, pay `4%`.
- If monthly revenue meets or exceeds quota, pay `7%` on all revenue.
- If monthly revenue is at least `120%` of quota, pay `10%` on all revenue.

Each plan implements the same `CommissionPlan` interface. The calculator asks the plan for the amount and does not contain `if plan == TIERED` logic.

## Bonuses

Bonuses wrap the current payout. They can be combined.

- **New-logo bonus**: `500` for each deal marked as a new logo
- **Target bonus**: `1000` if monthly revenue meets or exceeds quota

A run with no bonuses should still produce a valid statement.

## Console flow

```
Sales Commission Calculator
1. Run sample month
2. Choose plan (FLAT, TIERED, QUOTA)
3. Toggle new-logo bonus
4. Toggle target bonus
5. Calculate and print statement
6. Exit
```

The first working version can start with option 1 and a hard-coded sample month. Menu options can follow once calculation works.

Example statement:

```
Salesperson : Amina Dlamini
Plan        : TIERED
Month       : 2026-12
Deals       : 4
Revenue     : 62000.00
Base        : 6740.00
Bonuses     : 1500.00
Total payout: 8240.00
```

Exact numbers will depend on the sample deals. The statement must show how the total was reached.

## Design targets

SOLID:

- **SRP**: separate deal data, plan rules, bonus rules, statement printing, and notifications
- **OCP**: add a new plan or bonus without editing the calculator
- **LSP**: every `CommissionPlan` can stand in for the interface and return a usable amount
- **ISP**: keep calculation, printing, and notification contracts small
- **DIP**: the calculator depends on `CommissionPlan`, `Bonus`, and `Notifier` abstractions

Patterns to apply:

- **Strategy**: commission plans
- **Factory**: create a plan from `FLAT`, `TIERED`, or `QUOTA`
- **Decorator**: bonuses wrap the payout
- **Builder**: assemble `CommissionStatement`
- **Observer**: after calculation, notify payroll and the sales manager

Patterns to leave for later unless they appear naturally: Singleton, Adapter, Proxy, Chain of Responsibility.

## Suggested build order

Day 1:

- Maven project skeleton
- Domain classes
- Flat plan and a hard-coded sample run
- Printed statement

Day 2:

- Tiered and quota plans
- Plan factory
- Console menu
- Statement builder

Day 3:

- Bonus decorators
- Observers for payroll and manager notices
- Sample run that demonstrates each plan
- Short notes in this README on where each principle and pattern lives in the code

## Done when

- The sample month can be calculated with each of the three plans
- Bonuses can be switched on and off
- The statement shows revenue, base commission, bonuses, and total
- Adding a fourth plan would mean a new class plus a factory entry, with no change to the calculator
- This README names the classes that carry each applied principle and pattern
