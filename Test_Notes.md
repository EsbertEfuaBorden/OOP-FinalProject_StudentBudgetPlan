# Test notes (Latia): Category, Alert, forms and tables

How to use: open the app, do each step, and tick the box when you see the result.
Error messages are shown in **red** under the form. When a message is shown, nothing is saved and the app does not crash.

## 1. Expenses screen: table, edit and delete

| # | Do this | You should see | Done |
|---|---|---|---|
| 1 | Fill in the form (title, amount, date, category, type) and click **Add expense** | "Expense added." The expense appears in the table. | [ x ] |
| 2 | Click a row, click **Edit selected**, change the amount, click **Save changes** | "Expense updated." The table shows the new amount. | [x ] |
| 3 | Click a row, click **Delete selected**, choose **No** | Nothing is deleted. | [ x] |
| 4 | Click a row, click **Delete selected**, choose **Yes** | "Expense deleted." The row is gone. | [ x] |
| 5 | Click **Edit selected** or **Delete selected** with no row clicked | "Click an expense in the table first." | [x ] |

## 2. Input checks (clear messages, no crash)

| # | Do this | You should see | Done |
|---|---|---|---|
| 6 | Click **Add expense** with an empty form | "Please enter the title." | [ x] |
| 7 | Type a title, leave the amount empty, click **Add expense** | "Please enter the amount." | [x ] |
| 8 | Amount `abc` | "The amount must be a number, for example 25.50." | [x ] |
| 9 | Amount `0` or `-10` | "The amount must be more than 0." | [x ] |
| 10 | Title with only spaces | "Please enter the title." | [x ] |

(The category box always has a category chosen. If it were empty, the message would be "Please choose a category.")

## 3. Category (tests `Category.java`)

| # | Do this | You should see | Done |
|---|---|---|---|
| 11 | Open the **Category** drop-down on the Expenses screen | It lists Food, Transport, Airtime & Data, Books & Supplies, Entertainment, Rent & Utilities, Other. | [ ] |
| 12 | Add an expense with category Transport | The table shows **Transport** in the Category column. | [ x] |
| 13 | Open the **Category** drop-down on the Budget screen | It shows the same list of categories. | [x] |

## 4. Budget screen and Alert (tests `Alert.java`)

| # | Do this | You should see | Done |
|---|---|---|---|
| 14 | Total limit `abc` | "The total limit must be a number, for example 25.50." | [x ] |
| 15 | Category limit `-3` | "The limit cannot be negative." | [x] |
| 16 | Set the Food limit to `800`. Add Food expenses totalling `500` | Food bar at 62.5%, status **OK**. No alert. | [x ] |
| 17 | Add `200` more Food (700 in total) | 87.5%, status **Warning**. The Dashboard shows an alert message: "Food: warning. You have used 87.5% ..." | [x ] |
| 18 | Add `150` more Food (850 in total) | 106.3%, status **OVER BUDGET**. The Dashboard shows "Food: OVER BUDGET. ..." | [x] |

## 5. Category and Alert on their own (what each method should do)

| # | Check | Expected result | Done |
|---|---|---|---|
| 19 | `new Category("Food")` then `getName()` | "Food" | [x ] |
| 20 | `new Category("  Food  ")` | The name is trimmed to "Food". | [x ] |
| 21 | `new Category("")` or `new Category(null)` | Throws IllegalArgumentException: "Category name cannot be empty." | [x ] |
| 22 | `new Category("A,B")` | The comma is replaced: name is "A;B" (keeps the CSV file correct). | [x ] |
| 23 | `new Category("food").equals(new Category("FOOD"))` | true (capital letters do not matter). | [x] |
| 24 | `Category.defaultCategories()` | A list of 7 categories (Food, Transport, Airtime & Data, Books & Supplies, Entertainment, Rent & Utilities, Other). | [ x] |
| 25 | `new Alert(food, "Food: warning")` | `getLevel()` is WARNING, `isOverBudget()` is false, `getMessage()` and `toString()` give the text. | [x] |
| 26 | `new Alert(food, "Over", Alert.Level.OVER_BUDGET)` | `isOverBudget()` is true. | [x ] |
| 27 | `new Alert(null, "Overall budget used")` | Allowed: a null category means the alert is about the overall monthly limit. | [x ] |


