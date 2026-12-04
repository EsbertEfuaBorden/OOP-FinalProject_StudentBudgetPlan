package budgetplanner.logic;
import budgetplanner.model.Category;
import budgetplanner.model.Expense;
import budgetplanner.model.Budget;
import budgetplanner.model.Alert;
import budgetplanner.model.Wallet;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;


public class BudgetMonitor {
    private final double warnLevel;
    public BudgetMonitor() {
        this.warnLevel = 0.8; // 80% of the budget
    }

    public BudgetMonitor(double warnLevel){
        this.warnLevel = warnLevel;
    }

    public List<Alert> check(Wallet wallet, Budget budget)
    {
        List<Alert> alerts = new ArrayList<>();
        if (budget == null || wallet == null) {
            return alerts;
        }

        YearMonth month= budget.getMonth();
        Map<String, Double> spentByCategory = new HashMap<>();
        Map<String, Category> categoryObjects = new HashMap<>();

        for(Expense expense : wallet.getExpenses()) {
            double amt= expense.amountFor(month);
            if (amt > 0) {
                Category cat = expense.getCategory();
                String key= cat.getName().toLowerCase();
                spentByCategory.put(key, spentByCategory.getOrDefault(key, 0.0) + amt);
                categoryObjects.putIfAbsent(key, cat);
            }
        }
        for (Map.Entry<String, Double> entry : spentByCategory.entrySet()) {
            String key = entry.getKey();
            double spent = entry.getValue();
            Category category = categoryObjects.get(key);
            double limit = budget.getLimit(category);
            if (limit<=0) continue; // no limit set for this category
            }

            double ratio = spent / limit;
            double percentage = ratio * 100;
            if (ratio >= 1.0) {
                String msg=String.format(
                    "OVER BUDGET (%s): Spent GH₵%.2f of GH₵%.2f limit (%.2f%%).",
                    category.getName(), spent, limit, percentage
                );
                alerts.add(new Alert(category, msg, true));
            } else if (ratio >= warnLevel) {
                String msg=String.format(
                    "Warning (%s): Spent GH₵%.2f of GH₵%.2f limit (%.2f%%).",
                    category.getName(), spent, limit, percentage
                );
                alerts.add(new Alert(category, msg, false));
            }
        }
        return alerts;
    }

    

