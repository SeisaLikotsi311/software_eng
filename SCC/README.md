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

## How a calculation works

`SccApplication` creates the concrete classes and connects them when the app starts. Choosing option 1 or 5 then follows this path:

```
ConsoleMenu
  -> PayoutService.closeMonth
       1. SalespersonRepository    load the salesperson
       2. CommissionPlanFactory    turn their plan code into a plan (skipped if a plan was picked in the menu)
       3. DealRepository           load their deals for the month
       4. CommissionCalculator     sum the deals
            -> CommissionPlan      work out base commission
            -> Bonus (0 or more)   work out each bonus
            -> CommissionStatement.Builder   assemble the result and its total
       5. StatementRepository      save the statement
       6. StatementPublisher       tell each subscriber, in this order
            -> StatementPrinter
            -> PayrollNotifier
            -> SalesManagerNotifier
```

If a step fails, the later steps do not run. The menu prints a message and stays open.

| Package | Contents |
| --- | --- |
| `domain` | Data: salesperson, deal, statement |
| `plan` | Commission plans and their factory |
| `bonus` | Bonus rules |
| `calculation` | The calculator, and the service that runs the steps in order |
| `persistence` | Repository interfaces and their JDBC versions |
| `notify` | The publisher and the notifiers |
| `console` | The menu and statement layout |
| `config` | Database settings and connections |

## Running

1. Copy `.env.example` to `.env` and fill in the database URL.
2. Run `src/main/resources/db/schema.sql`, then `seed.sql`, in the Supabase SQL editor. Both can be run again safely.
3. From the `SCC` folder:

```
export "$(grep '^SUPABASE_DB_URL=' .env)"
mvn -q compile exec:java
```

Run the tests with `mvn test`. They use a temporary local Postgres and never contact Supabase.

### Database URL

The Java driver needs the login at the end of the URL. Supabase may show it before the host, which does not work here.

```
Works:         jdbc:postgresql://HOST:5432/postgres?user=USER&password=PASSWORD&sslmode=require
Does not work: jdbc:postgresql://USER:PASSWORD@HOST:5432/postgres
```

- Do not leave square brackets around the password.
- Symbols in the password must be URL-encoded: `&` becomes `%26`, `%` becomes `%25`, `+` becomes `%2B`, `#` becomes `%23`, `@` becomes `%40`. A password of only letters and numbers avoids this.
- Run the `export` line again in each new terminal window, and after changing `.env`.

### Checking the app by hand

Start the app fresh, then work down the table in order. The totals assume the deals in `seed.sql`.

| Type | What it does | Expected total |
| --- | --- | --- |
| `1` | Own plan with both bonuses | `6340.00` |
| `5` | Own plan, no bonuses | `4840.00` |
| `2`, `FLAT`, `5` | Flat plan | `3100.00` |
| `2`, `QUOTA`, `5` | Quota plan | `6200.00` |
| `3`, `5` | Quota plan with the new-logo bonus | `6700.00` |
| `4`, `5` | Quota plan with both bonuses | `7700.00` |
| `2`, `GOLD` | Unknown plan | An error; the plan stays `QUOTA` |
| `6` | Exit | |

## Extending the app

**Add a commission plan**

1. Write a class that implements `CommissionPlan`, with its own `CODE`.
2. Add one `case` to `CommissionPlanFactory`.
3. Add a test for the new plan, and its code to `CommissionPlanFactoryTest`.
4. Add the code to the option 2 text in `ConsoleMenu`. The menu already accepts it, because the factory decides which codes are valid.

**Add a bonus**

1. Write a class that implements `Bonus`, returning zero when it does not apply.
2. Add a test for it.
3. Add a toggle to `ConsoleMenu`.

**Add a notification**

1. Write a class that implements `Notifier`.
2. Subscribe it in `SccApplication.createPublisher`.

None of these change `CommissionCalculator` or `PayoutService`. That is Open/Closed in practice.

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

## Design decisions

| Decision | Reason |
| --- | --- |
| Bonuses are strategies, not decorators | Each bonus returns its own amount and the calculator adds them up. This is simpler than wrapping one payout in another, and the statement can show bonuses separately from base commission. |
| Unknown plan codes are rejected | Falling back to a default plan would let a typo in the database pay someone under the wrong rule. |
| One simple factory, not Factory Method | Factory Method lets subclasses decide what to create. Here one class choosing from three codes is enough. |
| The calculator does not load, save, print, or notify | It can be tested without a database, and it changes only when the way a payout is put together changes. |
| The statement is saved before anyone is notified | Nobody is told about a payout that failed to save. |
| The builder works out the total | There is no way to set it, so a built statement always adds up. Naming each value also avoids mixing up several amounts in a row. |
| The statement records the plan that was used | The menu can override the salesperson's own plan, so their stored code could be wrong for that run. |
| The printer is a subscriber | `PayoutService` and `ConsoleMenu` do not need to know that statements are printed. |
| `DataAccessException` wraps SQL errors | Callers never see that JDBC is behind a repository. The menu hides the original error because it can contain the connection URL. |
| Money uses `BigDecimal`, rounded once | `double` cannot store amounts such as `0.10` exactly. Tiers are summed before rounding so small errors do not build up. |
| Every calculation adds a row | Earlier results are kept, and `created_at` shows which is newest. |
| Row level security has no policies | Supabase can expose tables through a web API. This blocks that API, while the app still works because it connects as the tables' owner. |
| Repository tests use a temporary Postgres | They run the real SQL scripts without touching Supabase data. |
