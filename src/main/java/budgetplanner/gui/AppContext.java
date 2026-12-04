package budgetplanner.gui;

import budgetplanner.logic.Budget;
import budgetplanner.logic.BudgetMonitor;
import budgetplanner.logic.MonthlySummary;
import budgetplanner.logic.Wallet;
import budgetplanner.model.Alert;
import budgetplanner.model.Category;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Consumer;

/**
 * The one shared object every screen talks to. It holds the Wallet, Budget and
 * MonthlySummary, the month that is currently being viewed, and a simple
 * "something changed" signal. Any screen that changes data calls fireChange(),
 * and every screen refreshes itself. This is what keeps the screens in sync.
 */
public class AppContext {

    public enum Page {
        DASHBOARD("Dashboard", "◧"),
        EXPENSES("Expenses", "☰"),
        BUDGET("Budget", "◔"),
        SUMMARY("Summary", "▤");

        public final String title;
        public final String glyph;
        Page(String title, String glyph) { this.title = title; this.glyph = glyph; }
    }

    public enum ToastKind { OK, INFO, WARN, ERROR }

    public interface Toaster {
        void show(String message, ToastKind kind, String actionLabel, Runnable action);
    }

    public final Wallet wallet;
    public final Budget budget;
    public final MonthlySummary summary;

    private final BudgetMonitor monitor = new BudgetMonitor();
    private final List<Runnable> listeners = new ArrayList<>();

    private Consumer<Page> navigator = page -> { };
    private Toaster toaster = (m, k, a, r) -> { };
    private Runnable addMoneyHandler = () -> { };
    private Runnable newExpenseHandler = () -> { };
    private Consumer<Category> expenseFilterHandler = category -> { };

    public AppContext(Wallet wallet, Budget budget) {
        this.wallet = wallet;
        this.budget = budget;
        this.summary = new MonthlySummary(wallet, budget);
    }

    // ------------------------------------------------------------ change signal

    public void onChange(Runnable listener) { listeners.add(listener); }

    public void fireChange() {
        for (Runnable listener : new ArrayList<>(listeners)) listener.run();
    }

    // ------------------------------------------------------------ the month being viewed

    public YearMonth getMonth() { return budget.getMonth(); }

    public void setMonth(YearMonth month) {
        if (month == null || month.equals(budget.getMonth())) return;
        budget.setMonth(month);
        fireChange();
    }

    public void shiftMonth(int months) { setMonth(getMonth().plusMonths(months)); }

    // ------------------------------------------------------------ navigation & shared actions

    public void setNavigator(Consumer<Page> navigator) { this.navigator = navigator; }
    public void navigate(Page page) { navigator.accept(page); }

    public void setToaster(Toaster toaster) { this.toaster = toaster; }
    public void toast(String message, ToastKind kind) { toaster.show(message, kind, null, null); }
    public void toast(String message, ToastKind kind, String actionLabel, Runnable action) {
        toaster.show(message, kind, actionLabel, action);
    }

    public void setAddMoneyHandler(Runnable handler) { this.addMoneyHandler = handler; }
    public void requestAddMoney() { addMoneyHandler.run(); }

    public void setNewExpenseHandler(Runnable handler) { this.newExpenseHandler = handler; }
    public void requestNewExpense() {
        navigate(Page.EXPENSES);
        newExpenseHandler.run();
    }

    public void setExpenseFilterHandler(Consumer<Category> handler) { this.expenseFilterHandler = handler; }
    /** Opens the Expenses screen, optionally already filtered to one category. */
    public void showExpenses(Category category) {
        expenseFilterHandler.accept(category);
        navigate(Page.EXPENSES);
    }

    // ------------------------------------------------------------ shared calculations

    /** Every category that has either spending or a limit, in a stable order. */
    public List<Category> allCategories() {
        LinkedHashSet<Category> set = new LinkedHashSet<>(wallet.getCategories());
        set.addAll(budget.getCategoryLimits().keySet());
        return new ArrayList<>(set);
    }

    public BigDecimal spentIn(Category category, YearMonth month) {
        return wallet.getSpendingByCategory(month).getOrDefault(category, BigDecimal.ZERO);
    }

    public double percentUsed(BigDecimal spent, BigDecimal limit) {
        return monitor.percentUsed(spent.doubleValue(), limit.doubleValue());
    }

    /**
     * The alerts shown on the Dashboard and Summary. Combines the "over the limit"
     * alerts from MonthlySummary with "nearly at the limit" warnings (80%+).
     */
    public List<Alert> getAlerts() {
        YearMonth month = getMonth();
        List<Alert> alerts = new ArrayList<>();
        for (Alert alert : summary.getAlerts(month)) {
            if (alert.getLevel() != Alert.Level.INFO) alerts.add(alert);
        }

        BigDecimal total = wallet.getMonthlySpending(month);
        BigDecimal limit = budget.getMonthlyLimit();
        double pct = percentUsed(total, limit);
        if (limit.signum() > 0 && pct >= 80 && pct < 100) {
            alerts.add(new Alert("Monthly budget almost used",
                    String.format("You have used %.0f%% of your monthly budget.", pct), Alert.Level.WARNING));
        }
        for (Category category : allCategories()) {
            BigDecimal catLimit = budget.getCategoryLimit(category);
            double catPct = percentUsed(spentIn(category, month), catLimit);
            if (catLimit.signum() > 0 && catPct >= 80 && catPct <= 100) {
                alerts.add(new Alert(category.getDisplayName() + (catPct >= 100 ? " limit reached" : " almost at its limit"),
                        String.format("%.0f%% of the %s limit is used.", catPct, category.getDisplayName()),
                        Alert.Level.WARNING));
            }
        }

        if (alerts.isEmpty()) {
            alerts.add(new Alert("Looking good", "No budget limits are close to being exceeded this month.",
                    Alert.Level.INFO));
        }
        alerts.sort((a, b) -> Boolean.compare(b.isOverBudget(), a.isOverBudget()));
        return alerts;
    }
}
