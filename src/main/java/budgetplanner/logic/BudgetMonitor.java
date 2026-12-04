package budgetplanner.logic;

import budgetplanner.model.Alert;
import budgetplanner.model.Category;

public class BudgetMonitor {

    public double percentUsed(double spent, double limit) {
        if (limit <= 0) return 0;
        return (spent / limit) * 100;
    }

    public Alert checkAmount(Category category, String name, double spent, double limit) {
        if (limit <= 0) return null;

        if (spent > limit) {
            return new Alert(name, "You have exceeded this limit.",
                    Alert.Level.OVER_BUDGET);
        }

        if (spent >= limit * 0.8) {
            return new Alert(name, "You are approaching this limit.",
                    Alert.Level.WARNING);
        }

        return null;
    }
}
