# Sales Commission Calculator

Console Java app that calculates a salesperson's monthly commission and prints a payout statement.

This is project 1 in `software_eng`.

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
- Postgres on Supabase for salespeople, deals, and saved statements
- One salesperson run at a time
- Three commission plans
- Optional bonuses
- Printed payout statement
- Simple notifications after calculation

Out of scope for this first version:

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
| `CommissionStatement` | Final result: deal count, revenue, base pay, bonuses, total |
| `CommissionCalculator` | Works out the payout for one salesperson and one month |
| `PayoutService` | Closes a month: load, calculate, save, then publish |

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

Each bonus calculates its own amount, and the calculator adds the amounts to base commission. They can be combined.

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

Option 1 uses the salesperson's own plan with both bonuses and ignores the settings below it. Option 5 uses the plan and bonuses chosen in options 2 to 4; until those are changed, that is the salesperson's own plan with no bonuses.

The app always runs the sample salesperson and month. Every calculation is saved as a new row in `commission_statements`.

Example statement:

```
Salesperson : Amina Dlamini
Plan        : TIERED
Month       : 2026-12
Deals       : 4
Revenue     : 62000.00
Base        : 4840.00
Bonuses     : 1500.00
Total payout: 6340.00
```

This is what option 1 prints for the deals in `seed.sql`, followed by the payroll and sales manager notifications.

## Running

1. Copy `.env.example` to `.env` and fill in the database URL.
2. Run `src/main/resources/db/schema.sql`, then `seed.sql`, in the Supabase SQL editor. Both can be run again safely.
3. From the `SCC` folder:

```
export "$(grep '^SUPABASE_DB_URL=' .env)"
mvn -q compile exec:java
```

Run the tests with `mvn test`. They use a temporary local Postgres and never contact Supabase.

## Design targets

SOLID:

- **SRP**: separate deal data, plan rules, bonus rules, statement printing, and notifications
- **OCP**: add a new plan or bonus without editing the calculator
- **LSP**: every `CommissionPlan` can stand in for the interface and return a usable amount
- **ISP**: keep calculation, printing, and notification contracts small
- **DIP**: the calculator depends on the `CommissionPlan` and `Bonus` abstractions, the payout service on the repository interfaces, and the publisher on `Notifier`

Patterns to apply:

- **Strategy**: commission plans (one per run) and bonuses (zero or more per run)
- **Factory**: create a plan from `FLAT`, `TIERED`, or `QUOTA`
- **Builder**: assemble `CommissionStatement`
- **Observer**: after calculation, notify payroll and the sales manager

Patterns to leave for later unless they appear naturally: Singleton, Adapter, Decorator, Proxy, Chain of Responsibility.

## Done when

- The sample month can be calculated with each of the three plans
- Bonuses can be switched on and off
- The statement shows revenue, base commission, bonuses, and total
- Adding a fourth plan would mean a new class plus a factory entry, with no change to the calculator
- This README names the classes that carry each applied principle and pattern

## Where to find each principle and pattern

| Principle | Classes |
| --- | --- |
| **SRP** | `Deal` holds data, `TieredCommissionPlan` holds a plan rule, `NewLogoBonus` holds a bonus rule, `StatementPrinter` handles layout, `PayrollNotifier` handles one notification |
| **OCP** | `CommissionCalculator` works with any new `CommissionPlan` or `Bonus` without being edited |
| **LSP** | `FlatCommissionPlan`, `TieredCommissionPlan`, and `QuotaCommissionPlan` accept the same inputs and return an amount rounded to cents |
| **ISP** | `Notifier`, `Bonus`, `ConnectionFactory`, and the three repository interfaces have one method each |
| **DIP** | `PayoutService` depends on `SalespersonRepository`, `DealRepository`, and `StatementRepository`; `SccApplication` supplies the JDBC versions |

| Pattern | Classes |
| --- | --- |
| **Strategy** | `CommissionPlan` with its three plans; `Bonus` with `NewLogoBonus` and `TargetBonus` |
| **Factory** | `CommissionPlanFactory` |
| **Builder** | `CommissionStatement.Builder` |
| **Observer** | `StatementPublisher` is the subject; `PayrollNotifier`, `SalesManagerNotifier`, and the `StatementPrinter` subscription are the observers |
