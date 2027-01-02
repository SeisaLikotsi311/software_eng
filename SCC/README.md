# Sales Commission Calculator

Java app that calculates a salesperson's monthly commission and produces a payout statement. Use it from the terminal, or in the browser through a React frontend that calls a REST API.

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
- REST API and a React frontend
- Postgres on Supabase for salespeople, deals, and saved statements
- One salesperson run at a time
- Three commission plans
- Optional bonuses
- Previewing a statement without saving it
- Closing a month once per salesperson
- Printed payout statement
- History of saved statements
- Adding salespeople and deals
- Every feature in both the terminal and the web page
- Simple notifications after calculation

Out of scope for now:

- Real payroll or email integration
- Multi-currency
- Commission splits across several people
- Authentication, so the API only accepts requests from the same computer

Java 25 and Maven are available locally. The REST API uses Spring Boot; the terminal app and the commission rules do not.

## Domain

| Concept | Meaning |
| --- | --- |
| `Salesperson` | Person being paid: id, name, plan code, monthly quota |
| `Deal` | Closed sale: id, product, amount, close date, new-logo flag |
| `CommissionPlan` | Rule that turns deals into base commission |
| `Bonus` | Extra amount added after base commission |
| `CommissionStatement` | Final result: deal count, revenue, base pay, bonuses, total |
| `SavedStatement` | A stored statement, with its id and the time it was saved |
| `CommissionCalculator` | Works out the payout for one salesperson and one month |
| `PayoutService` | Previews a statement, or closes a month: load, calculate, save, then publish |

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
 1. Quick preview (own plan, both bonuses)
 2. Choose plan (FLAT, TIERED, QUOTA)
 3. Toggle new-logo bonus
 4. Toggle target bonus
 5. Preview statement
 6. Show saved statements
 7. Choose salesperson
 8. Choose month
 9. Add a salesperson
10. Add a deal
11. Close month
 0. Exit
```

Option 1 uses the salesperson's own plan with both bonuses and ignores the settings below it. Options 5 and 11 use the plan and bonuses chosen in options 2 to 4; until those are changed, that is the salesperson's own plan with no bonuses.

The app starts with the first salesperson by name and December 2026, the month of the sample deals. Options 7 and 8 change them, and a newly added salesperson is selected automatically. In the forms, leave an answer blank to cancel. Previews save nothing.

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

This is what option 1 previews for the deals in `seed.sql`.

## How a calculation works

There are two ways in, and both use the same `PayoutService`:

| | Terminal | REST API |
| --- | --- | --- |
| Started by | `SccApplication` | `ApiApplication` |
| Classes connected by | `SccApplication`, by hand | `ApiConfiguration`, through Spring |
| Takes the user's choices | `ConsoleMenu` | `StatementController` |
| Shows the statement | `StatementPrinter` | JSON in the response, displayed by the React app |

Menu option 11 and `POST /api/statements` close a month along this path. Options 1 and 5, and `POST /api/statements/preview`, do steps 1 to 4 and stop, so nothing is saved and nobody is told.

```
ConsoleMenu or StatementController
  -> PayoutService.closeMonth
       1. SalespersonRepository    load the salesperson
       2. CommissionPlanFactory    turn their plan code into a plan (skipped if the user picked a plan)
       3. DealRepository           load their deals for the month
       4. CommissionCalculator     sum the deals
            -> CommissionPlan      work out base commission
            -> Bonus (0 or more)   work out each bonus
            -> CommissionStatement.Builder   assemble the result and its total
       5. StatementRepository      save the statement, or refuse if the month is already closed
       6. StatementPublisher       tell each subscriber, in this order
            -> StatementPrinter        (terminal only)
            -> PayrollNotifier
            -> SalesManagerNotifier
```

History does not use this path, because nothing is calculated. Menu option 6 and `GET /api/statements` read straight from `StatementHistory`.

If a step fails, the later steps do not run. The menu prints a message and stays open; the API returns an error response.

| Package | Contents |
| --- | --- |
| `domain` | Data: salesperson, deal, statement |
| `plan` | Commission plans and their factory |
| `bonus` | Bonus rules and their factory |
| `entry` | Checking and adding salespeople and deals |
| `calculation` | The calculator, and the service that runs the steps in order |
| `persistence` | Repository interfaces and their JDBC versions |
| `notify` | The publisher and the notifiers |
| `console` | The menu, its forms, and the statement and history layouts |
| `api` | The REST API: endpoints, error responses, and Spring setup |
| `config` | Database settings and connections |

## Closing a month

Closing a month makes a salesperson's commission for that month final: the statement is saved and payroll is told to pay it. That must happen once, or payroll would pay twice.

| Action | Saves and tells payroll | How often |
| --- | --- | --- |
| Preview | No | Any number of times, with any plan or bonuses |
| Close | Yes | Once per salesperson and month |

- A second close is refused, for example with "December 2026 is already closed for Amina Dlamini". A unique index in `schema.sql` enforces this, so it holds even when two people close at the same moment.
- A deal with a close date in a closed month is refused, because it would never be paid.
- A closed month cannot be reopened in the app.

## How a new deal is checked

The terminal and the API both call `DealService.add`, which passes the deal through a chain of checks:

```
ProductCheck -> AmountCheck -> CloseDateCheck -> SalespersonExistsCheck -> MonthOpenCheck -> stored
```

Each check rejects the deal with a message or hands it to the next one. The first rejection stops the chain and nothing is stored.

| Check | Rejects |
| --- | --- |
| `ProductCheck` | A missing product |
| `AmountCheck` | An amount that is missing, not above zero, too large, or has more than two decimals |
| `CloseDateCheck` | A missing date, or one in the future |
| `SalespersonExistsCheck` | Someone who is not in the system |
| `MonthOpenCheck` | A close date in a month that is already closed for that person |

`SalespersonService` checks a new salesperson's name, plan code, and quota. The quota must be above zero.

## Running

1. Copy `.env.example` to `.env` and fill in the database URL.
2. Run `src/main/resources/db/schema.sql`, then `seed.sql`, in the Supabase SQL editor. Both can be run again safely.
3. From the `SCC` folder, load the database URL:

```
export "$(grep '^SUPABASE_DB_URL=' .env)"
```

4. Start the version you want:

```
mvn -q compile exec:java     # terminal app
mvn spring-boot:run          # REST API on http://localhost:8080, stop with Ctrl+C
```

5. For the web page, leave the API running and open a second terminal window in `SCC/frontend`:

```
npm install                  # first time only
npm run dev                  # then open http://localhost:5173
```

Run the tests with `mvn test`. They use a temporary local Postgres and never contact Supabase. Run the frontend tests with `npm test` in `SCC/frontend`; they need no server.

### Database URL

The Java driver needs the login at the end of the URL. Supabase may show it before the host, which does not work here.

```
Works:         jdbc:postgresql://HOST:5432/postgres?user=USER&password=PASSWORD&sslmode=require
Does not work: jdbc:postgresql://USER:PASSWORD@HOST:5432/postgres
```

- Do not leave square brackets around the password.
- Symbols in the password must be URL-encoded: `&` becomes `%26`, `%` becomes `%25`, `+` becomes `%2B`, `#` becomes `%23`, `@` becomes `%40`. A password of only letters and numbers avoids this.
- Run the `export` line again in each new terminal window, and after changing `.env`.

### React frontend

The page in `frontend` has a form to preview a statement and close its month, forms to add a deal or a salesperson, and a list of saved statements. It contains no commission rules: it sends the user's choices to the API and displays the answer.

| File in `frontend/src` | Job |
| --- | --- |
| `App.tsx` | Keeps the page's state and calls the API |
| `components/CommissionForm.tsx` | Collects the choices for a calculation |
| `components/DealForm.tsx` | Adds a deal |
| `components/SalespersonForm.tsx` | Adds a salesperson |
| `components/FormResult.tsx` | Shows whether adding worked |
| `components/StatementPanel.tsx` | Shows whether a statement is a preview, and closes the month |
| `components/StatementView.tsx` | Displays a statement |
| `components/HistoryTable.tsx` | Lists the saved statements |
| `useSubmit.ts` | Runs a form's request and tracks its result |
| `api/client.ts` | Sends requests and turns failures into readable messages |
| `api/types.ts` | The JSON shapes, matching the Java records |
| `format.ts` | Turns amounts, months, and codes into text |

During development, Vite passes `/api` requests on to port 8080 (see `vite.config.ts`). Plan and bonus choices come from the API, so new ones appear without a frontend change.

### REST API

| Endpoint | Purpose |
| --- | --- |
| `GET /api/salespeople` | List the salespeople |
| `POST /api/salespeople` | Add a salesperson |
| `POST /api/deals` | Add a deal |
| `GET /api/plans` | List the plan codes |
| `GET /api/bonuses` | List the bonus codes |
| `GET /api/statements` | List the 50 most recently saved statements, newest first |
| `POST /api/statements/preview` | Calculate a statement without saving it |
| `POST /api/statements` | Close the month: save the statement and tell payroll |

With the API running, try it from a second terminal window:

```
curl http://localhost:8080/api/plans

curl -X POST http://localhost:8080/api/statements/preview \
  -H 'Content-Type: application/json' \
  -d '{"salespersonId":"sp-amina","month":"2026-12","planCode":"TIERED","bonuses":["NEW_LOGO","TARGET"]}'
```

The second command returns a statement with a `totalPayout` of `6340.00` and saves nothing. Sending the same request to `/api/statements` closes the month. Leave out `planCode` to use the salesperson's own plan, and `bonuses` to apply none.

| Status | Meaning |
| --- | --- |
| `200` | The list or preview was returned |
| `201` | The statement, salesperson, or deal was saved |
| `400` | The request is wrong, for example an unknown plan code |
| `409` | The month is already closed for that salesperson |
| `503` | The database could not be reached or queried |

Errors are JSON, with the explanation in `detail`.

### Checking the terminal app by hand

Start the app fresh, then work down the table in order. The totals assume the deals in `seed.sql`. Closing only works if December 2026 is still open for that salesperson; if it is not, pick another month with option `8` to try it.

| Type | What it does | Expected total |
| --- | --- | --- |
| `1` | Own plan with both bonuses | `6340.00` |
| `5` | Own plan, no bonuses | `4840.00` |
| `2`, `FLAT`, `5` | Flat plan | `3100.00` |
| `2`, `QUOTA`, `5` | Quota plan | `6200.00` |
| `3`, `5` | Quota plan with the new-logo bonus | `6700.00` |
| `4`, `5` | Quota plan with both bonuses | `7700.00` |
| `11`, `n` | Preview, then decide not to close | `7700.00`, and nothing is saved |
| `11`, `y` | Close the month | `7700.00`, plus the payroll and sales manager messages |
| `11`, `y` | Try to close it again | An error: the month is already closed |
| `2`, `GOLD` | Unknown plan | An error; the plan stays `QUOTA` |
| `6` | Show the latest 50 saved statements | The month closed above |
| `2`, blank | Back to the own plan | The menu shows `own plan` |
| `0` | Exit | |

## Extending the app

**Add a commission plan**

1. Write a class that implements `CommissionPlan`, with its own `CODE`.
2. Add one entry to `CommissionPlanFactory`. The menu and the API then offer it automatically.
3. Add a test for the new plan, and its code to `CommissionPlanFactoryTest` and `ApiTest`.

**Add a bonus**

1. Write a class that implements `Bonus`, with its own `CODE`, returning zero when it does not apply.
2. Add one entry to `BonusFactory`. The API then offers it automatically.
3. Add a toggle to `ConsoleMenu`.
4. Add a test for the new bonus, and its code to `BonusFactoryTest` and `ApiTest`.

**Add a check for new deals**

1. Write a class that extends `DealCheck`.
2. Add it to the chain in `DealService`, before `SalespersonExistsCheck` if it does not need the database.
3. Add its cases to `EntryServicesTest`.

**Add any other feature**

Put the rule in a service, then offer it in both `ConsoleMenu` and the API and web page.

**Add a notification**

1. Write a class that implements `Notifier`.
2. Subscribe it in `SccApplication.createPublisher` for the terminal, and in `ApiConfiguration.statementPublisher` for the API.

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
- **Factory**: create a plan from `FLAT`, `TIERED`, or `QUOTA`, and bonuses from `NEW_LOGO` and `TARGET`
- **Builder**: assemble `CommissionStatement`
- **Observer**: after calculation, notify payroll and the sales manager
- **Chain of Responsibility**: check a new deal one step at a time

Patterns to leave for later unless they appear naturally: Singleton, Adapter, Decorator, Proxy.

## Done when

- The sample month can be calculated with each of the three plans
- Bonuses can be switched on and off
- The statement shows revenue, base commission, bonuses, and total
- Adding a fourth plan would mean a new class plus a factory entry, with no change to the calculator
- This README names the classes that carry each applied principle and pattern

## Where to find each principle and pattern

| Principle | Classes |
| --- | --- |
| **SRP** | `Deal` holds data, `TieredCommissionPlan` holds a plan rule, `NewLogoBonus` holds a bonus rule, `StatementPrinter` handles layout, `PayrollNotifier` handles one notification, `ApiExceptionHandler` chooses HTTP error codes |
| **OCP** | `CommissionCalculator` works with any new `CommissionPlan` or `Bonus` without being edited; the REST API was added without changing it or `PayoutService` |
| **LSP** | `FlatCommissionPlan`, `TieredCommissionPlan`, and `QuotaCommissionPlan` accept the same inputs and return an amount rounded to cents |
| **ISP** | `Notifier`, `Bonus`, `ConnectionFactory`, and the repository interfaces have one method each; listing salespeople is a separate `SalespersonDirectory` and reading saved statements a separate `StatementHistory`, so `PayoutService` does not depend on either; adding data uses `SalespersonWriter` and `DealWriter`, and `ClosedMonths` answers one question for `MonthOpenCheck` |
| **DIP** | `PayoutService` depends on `SalespersonRepository`, `DealRepository`, and `StatementRepository`; `SccApplication` and `ApiConfiguration` supply the JDBC versions |

| Pattern | Classes |
| --- | --- |
| **Strategy** | `CommissionPlan` with its three plans; `Bonus` with `NewLogoBonus` and `TargetBonus` |
| **Factory** | `CommissionPlanFactory`, `BonusFactory` |
| **Builder** | `CommissionStatement.Builder` |
| **Observer** | `StatementPublisher` is the subject; `PayrollNotifier`, `SalesManagerNotifier`, and the `StatementPrinter` subscription are the observers |
| **Chain of Responsibility** | `DealCheck` is the link; `ProductCheck`, `AmountCheck`, `CloseDateCheck`, `SalespersonExistsCheck`, and `MonthOpenCheck` are the steps, joined in `DealService` |

## Design decisions

| Decision | Reason |
| --- | --- |
| Bonuses are strategies, not decorators | Each bonus returns its own amount and the calculator adds them up. This is simpler than wrapping one payout in another, and the statement can show bonuses separately from base commission. |
| Unknown plan codes are rejected | Falling back to a default plan would let a typo in the database pay someone under the wrong rule. |
| One simple factory, not Factory Method | Factory Method lets subclasses decide what to create. Here one class with a list of codes is enough. |
| The calculator does not load, save, print, or notify | It can be tested without a database, and it changes only when the way a payout is put together changes. |
| The statement is saved before anyone is notified | Nobody is told about a payout that failed to save. |
| The builder works out the total | There is no way to set it, so a built statement always adds up. Naming each value also avoids mixing up several amounts in a row. |
| The statement records the plan that was used | The user can override the salesperson's own plan, so their stored code could be wrong for that run. |
| The printer is a subscriber | `PayoutService` does not need to know that the terminal prints the final statement. |
| `DataAccessException` wraps SQL errors | Callers never see that JDBC is behind a repository. The menu hides the original error because it can contain the connection URL. |
| Money uses `BigDecimal`, rounded once | `double` cannot store amounts such as `0.10` exactly. Tiers are summed before rounding so small errors do not build up. |
| A month can be closed once | Payroll must not be told to pay twice. The database enforces it, because a check in Java alone could be passed by two people at the same moment. |
| Previewing and closing are separate | Plans can be compared freely without saving anything or telling payroll. |
| The user sees a preview before closing | Closing cannot be undone in the app, so the amount is shown first. |
| A deal for a closed month is refused | It would be stored but never paid. |
| Row level security has no policies | Supabase can expose tables through a web API. This blocks that API, while the app still works because it connects as the tables' owner. |
| Repository tests use a temporary Postgres | They run the real SQL scripts without touching Supabase data. |
| The terminal app and API are separate programs | Each starts only what it needs, and both share `PayoutService`, so a rule cannot differ between them. |
| Spring is only used in the `api` package | The commission rules stay plain Java, so they can be tested and used without Spring. |
| Closing is a `POST` | It saves a row. A `GET` should never change data, because browsers may repeat it. |
| A repeated bonus code is used once | Sending `TARGET` twice must not pay the target bonus twice. |
| History shows stored amounts and never recalculates | A past payout must stay as it was paid, even if the rules change later. |
| `SavedStatement` wraps `CommissionStatement` | The id and time only exist after saving, so a new statement has no empty fields. |
| Deals use a chain, salespeople do not | Deal checks are likely to grow, and a chain lets one be added without editing the others. Three simple rules for a salesperson do not need it. |
| The checks that need the database run last | Simple mistakes are caught without a database call. |
| Too many decimals are rejected, not rounded | The stored amount is always the one that was entered. |
| A quota of zero is rejected | Any revenue would meet it and earn the highest rate. |
| Exit is option 0 | New menu options never move it. |
| The frontend contains no commission rules | The rules exist once, in Java. The terminal and the web page cannot disagree about a payout. |
| Buttons are disabled while they work | A double click must not send the same request twice. |
| The API only listens on this computer | It shows pay data and has no login yet. |
