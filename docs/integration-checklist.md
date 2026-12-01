# Integration checklist

## Before merging
- [ ] All teammates use the agreed base package `budgetplanner`.
- [ ] Confirm constructors and method signatures in `README.md`.
- [ ] Confirm `Expense` IDs remain stable when an expense is edited.
- [ ] Confirm `Category` is a shared enum, not separate category objects in each class.
- [ ] Confirm alert severity names and constructor.
- [ ] Ensure all branches are pushed before opening pull requests.

## During integration
- [ ] Merge Latia's Category and Alert work after comparing APIs.
- [ ] Merge Luther's Expense hierarchy and DataStore work after comparing APIs.
- [ ] Connect ExpensesView and BudgetView to the same Wallet and Budget instances.
- [ ] Replace Main.java demo data with DataStore load/save.
- [ ] Refresh DashboardView after wallet/budget changes.
- [ ] Run `mvn clean compile` and `mvn javafx:run`.

## Tuesday end-to-end test
- [ ] Add money to wallet.
- [ ] Add an expense and confirm balance decreases.
- [ ] Update an expense and confirm balance adjusts correctly.
- [ ] Delete an expense and confirm balance is restored.
- [ ] Set monthly and category limits.
- [ ] Check monthly totals for two different months.
- [ ] Confirm budget alerts for exceeded limits.
- [ ] Export CSV and TXT and inspect the files.
- [ ] Record bug, owner, severity and whether it blocks the demo.
