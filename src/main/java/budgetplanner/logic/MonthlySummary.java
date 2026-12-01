package budgetplanner.logic;

import budgetplanner.model.Alert;
import budgetplanner.model.Category;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Builds a report for one selected calendar month and exports it as CSV or TXT. */
public class MonthlySummary {
    private final Wallet wallet;
    private final Budget budget;

    public MonthlySummary(Wallet wallet, Budget budget) {
        this.wallet = Objects.requireNonNull(wallet);
        this.budget = Objects.requireNonNull(budget);
    }

    public YearMonth getMonth() { return YearMonth.now(); }

    public BigDecimal getTotalSpending(YearMonth month) {
        return wallet.getMonthlySpending(month);
    }

    public Map<Category, BigDecimal> getCategoryTotals(YearMonth month) {
        return new LinkedHashMap<>(wallet.getSpendingByCategory(month));
    }

    public BigDecimal getMonthlyLimit() { return budget.getMonthlyLimit(); }

    public BigDecimal getRemainingBudget(YearMonth month) {
        return budget.getRemainingBudget(month, wallet);
    }

    public Map<Category, BigDecimal> getCategoryRemaining(YearMonth month) {
        Map<Category, BigDecimal> result = new LinkedHashMap<>();
        for (Category category : Category.values())
            if (budget.getCategoryLimit(category).compareTo(BigDecimal.ZERO) > 0)
                result.put(category, budget.getRemainingCategoryBudget(category, month, wallet));
        return result;
    }

    public List<Alert> getAlerts(YearMonth month) {
        List<Alert> alerts = new ArrayList<>();
        BigDecimal total = getTotalSpending(month);
        if (total.compareTo(budget.getMonthlyLimit()) > 0) {
            alerts.add(new Alert("Monthly budget exceeded",
                    "You are over your monthly limit by " + money(total.subtract(budget.getMonthlyLimit())),
                    Alert.Level.DANGER));
        } else if (total.compareTo(budget.getMonthlyLimit()) == 0
                && budget.getMonthlyLimit().compareTo(BigDecimal.ZERO) > 0) {
            alerts.add(new Alert("Monthly budget reached",
                    "You have used your entire monthly budget.", Alert.Level.WARNING));
        }

        for (Map.Entry<Category, BigDecimal> entry : getCategoryRemaining(month).entrySet()) {
            if (entry.getValue().compareTo(BigDecimal.ZERO) < 0) {
                alerts.add(new Alert(entry.getKey().getDisplayName() + " budget exceeded",
                        "Over category limit by " + money(entry.getValue().abs()),
                        Alert.Level.WARNING));
            }
        }
        if (alerts.isEmpty()) {
            alerts.add(new Alert("Looking good", "No budget limits have been exceeded this month.",
                    Alert.Level.INFO));
        }
        return alerts;
    }

    public void exportCsv(YearMonth month, Path destination) throws IOException {
        Objects.requireNonNull(destination);
        try (BufferedWriter writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8)) {
            writer.write("Month,Category,Spent,Category Limit,Remaining");
            writer.newLine();
            Map<Category, BigDecimal> totals = getCategoryTotals(month);
            for (Category category : Category.values()) {
                BigDecimal spent = totals.getOrDefault(category, BigDecimal.ZERO);
                BigDecimal limit = budget.getCategoryLimit(category);
                if (spent.compareTo(BigDecimal.ZERO) > 0 || limit.compareTo(BigDecimal.ZERO) > 0) {
                    writer.write(csv(month.toString()) + "," + csv(category.getDisplayName()) + ","
                            + spent.toPlainString() + "," + limit.toPlainString() + ","
                            + limit.subtract(spent).toPlainString());
                    writer.newLine();
                }
            }
            writer.write(csv(month.toString()) + ",TOTAL," + getTotalSpending(month).toPlainString()
                    + "," + budget.getMonthlyLimit().toPlainString() + ","
                    + getRemainingBudget(month).toPlainString());
            writer.newLine();
        }
    }

    public void exportTxt(YearMonth month, Path destination) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8)) {
            writer.write("MONTHLY SPENDING SUMMARY — " + month);
            writer.newLine();
            writer.write("Total spent: " + money(getTotalSpending(month)));
            writer.newLine();
            writer.write("Monthly limit: " + money(budget.getMonthlyLimit()));
            writer.newLine();
            writer.write("Remaining: " + money(getRemainingBudget(month)));
            writer.newLine();
            writer.newLine();
            writer.write("SPENDING BY CATEGORY");
            writer.newLine();
            for (Category category : Category.values()) {
                BigDecimal spent = getCategoryTotals(month).getOrDefault(category, BigDecimal.ZERO);
                if (spent.compareTo(BigDecimal.ZERO) > 0) {
                    writer.write(category.getDisplayName() + ": " + money(spent));
                    writer.newLine();
                }
            }
            writer.newLine();
            writer.write("ALERTS");
            writer.newLine();
            for (Alert alert : getAlerts(month)) {
                writer.write("- [" + alert.getLevel() + "] " + alert.getTitle() + ": " + alert.getMessage());
                writer.newLine();
            }
        }
    }

    private static String money(BigDecimal value) { return "GH₵" + value.setScale(2, java.math.RoundingMode.HALF_UP); }
    private static String csv(String value) { return "\"" + value.replace("\"", "\"\"") + "\""; }
}
