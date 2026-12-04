package budgetplanner.logic;

import budgetplanner.model.Category;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Stores monthly and per-category spending limits. */
public class Budget {
    private BigDecimal monthlyLimit;
    private YearMonth month = YearMonth.now();
    private final Map<Category, BigDecimal> categoryLimits = new LinkedHashMap<>();

    public Budget() { this(BigDecimal.ZERO); }

    public Budget(BigDecimal monthlyLimit) {
        setMonthlyLimit(monthlyLimit);
    }

    public void setMonthlyLimit(BigDecimal limit) {
        this.monthlyLimit = requireNonNegative(limit, "Monthly limit");
    }

    public BigDecimal getMonthlyLimit() { return monthlyLimit; }

    public void setMonth(YearMonth month) {
        this.month = Objects.requireNonNull(month);
    }

    public YearMonth getMonth() { return month; }

    public void setTotalLimit(double limit) {
        setMonthlyLimit(BigDecimal.valueOf(limit));
    }

    public double getTotalLimit() {
        return monthlyLimit.doubleValue();
    }

    public void setLimit(Category category, double limit) {
        setCategoryLimit(category, BigDecimal.valueOf(limit));
    }

    public void setCategoryLimit(Category category, BigDecimal limit) {
        categoryLimits.put(Objects.requireNonNull(category), requireNonNegative(limit, "Category limit"));
    }

    public BigDecimal getCategoryLimit(Category category) {
        return categoryLimits.getOrDefault(Objects.requireNonNull(category), BigDecimal.ZERO);
    }

    public Map<Category, BigDecimal> getCategoryLimits() {
        return Collections.unmodifiableMap(categoryLimits);
    }

    public BigDecimal getRemainingBudget(YearMonth month, Wallet wallet) {
        Objects.requireNonNull(month);
        Objects.requireNonNull(wallet);
        return monthlyLimit.subtract(wallet.getMonthlySpending(month));
    }

    public BigDecimal getRemainingCategoryBudget(Category category, YearMonth month, Wallet wallet) {
        BigDecimal spent = wallet.getSpendingByCategory(month).getOrDefault(category, BigDecimal.ZERO);
        return getCategoryLimit(category).subtract(spent);
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String label) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException(label + " cannot be negative");
        return value;
    }
}
