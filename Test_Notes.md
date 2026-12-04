# Test notes (Latia): Category, Alert, forms and tables

How to use: open the app, do each step, and tick the box when you see the result.
Error messages are shown in **red** under the form. When a message is shown, nothing is saved and the app does not crash.

## 1. Expenses screen: table, edit and delete

| # | Do this | You should see | Done |
|---|---|---|---|
| 1 | Fill in the form (title, amount, date, category, type) and click **Add expense** | "Expense added." The expense appears in the table. | [ ] |
| 2 | Click a row, click **Edit selected**, change the amount, click **Save changes** | "Expense updated." The table shows the new amount. | [ ] |
| 3 | Click a row, click **Delete selected**, choose **No** | Nothing is deleted. | [ ] |
| 4 | Click a row, click **Delete selected**, choose **Yes** | "Expense deleted." The row is gone. | [ ] |
| 5 | Click **Edit selected** or **Delete selected** with no row clicked | "Click an expense in the table first." | [ ] |

## 2. Input checks (clear messages, no crash)

| # | Do this | You should see | Done |
|---|---|---|---|
| 6 | Click **Add expense** with an empty form | "Please enter the title." | [ ] |
| 7 | Type a title, leave the amount empty, click **Add expense** | "Please enter the amount." | [ ] |
| 8 | Amount `abc` | "The amount must be a number, for example 25.50." | [ ] |
| 9 | Amount `0` or `-10` | "The amount must be more than 0." | [ ] |
| 10 | Title with only spaces | "Please enter the title." | [ ] |

(The category box always has a category chosen. If it were empty, the message would be "Please choose a category.")

## 3. Category (tests `Category.java`)

| # | Do this | You should see | Done |
|---|---|---|---|
| 11 | Open the **Category** drop-down on the Expenses screen | It lists Food, Transport, Airtime & Data, Books & Supplies, Entertainment, Rent & Utilities, Other. | [ ] |
| 12 | Add an expense with category Transport | The table shows **Transport** in the Category column. | [ ] |
| 13 | Open the **Category** drop-down on the Budget screen | It shows the same list of categories. | [ ] |

## 4. Budget screen and Alert (tests `Alert.java`)

| # | Do this | You should see | Done |
|---|---|---|---|
| 14 | Total limit `abc` | "The total limit must be a number, for example 25.50." | [ ] |
| 15 | Category limit `-3` | "The limit cannot be negative." | [ ] |
| 16 | Set the Food limit to `800`. Add Food expenses totalling `500` | Food bar at 62.5%, status **OK**. No alert. | [ ] |
| 17 | Add `200` more Food (700 in total) | 87.5%, status **Warning**. The Dashboard shows an alert message: "Food: warning. You have used 87.5% ..." | [ ] |
| 18 | Add `150` more Food (850 in total) | 106.3%, status **OVER BUDGET**. The Dashboard shows "Food: OVER BUDGET. ..." | [ ] |

## 5. Category and Alert on their own (what each method should do)

| # | Check | Expected result | Done |
|---|---|---|---|
| 19 | `new Category("Food")` then `getName()` | "Food" | [ ] |
| 20 | `new Category("  Food  ")` | The name is trimmed to "Food". | [ ] |
| 21 | `new Category("")` or `new Category(null)` | Throws IllegalArgumentException: "Category name cannot be empty." | [ ] |
| 22 | `new Category("A,B")` | The comma is replaced: name is "A;B" (keeps the CSV file correct). | [ ] |
| 23 | `new Category("food").equals(new Category("FOOD"))` | true (capital letters do not matter). | [ ] |
| 24 | `Category.defaultCategories()` | A list of 7 categories (Food, Transport, Airtime & Data, Books & Supplies, Entertainment, Rent & Utilities, Other). | [ ] |
| 25 | `new Alert(food, "Food: warning")` | `getLevel()` is WARNING, `isOverBudget()` is false, `getMessage()` and `toString()` give the text. | [ ] |
| 26 | `new Alert(food, "Over", Alert.Level.OVER_BUDGET)` | `isOverBudget()` is true. | [ ] |
| 27 | `new Alert(null, "Overall budget used")` | Allowed: a null category means the alert is about the overall monthly limit. | [ ] |

## Status
Written by Latia on 4 December. Steps 1 to 18 need the real Wallet, Budget and BudgetMonitor from the team, so they will be ticked during integration. Steps 19 to 27 describe the behaviour of my own two classes.
