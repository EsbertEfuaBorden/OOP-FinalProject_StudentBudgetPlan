package budgetplanner.logic;

import budgetplanner.model.Category;
import budgetplanner.model.Expense;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.LinkedHashSet;

/** Holds the user's available funds and expense records. */
public class Wallet {
    private BigDecimal balance;
    private final List<Expense> expenses = new ArrayList<>();

    public Wallet() { this(BigDecimal.ZERO); }

    public Wallet(BigDecimal openingBalance) {
        this.balance = requireNonNegative(openingBalance, "Opening balance");
    }

    public void addMoney(BigDecimal amount) {
        balance = balance.add(requirePositive(amount, "Amount"));
    }

    public void addExpense(Expense expense) {
        Objects.requireNonNull(expense, "Expense cannot be null");
        if (balance.compareTo(expense.getAmount()) < 0)
            throw new IllegalStateException("Insufficient wallet balance");
        if (findExpense(expense.getId()) != null)
            throw new IllegalArgumentException("An expense with this ID already exists");
        expenses.add(expense);
        balance = balance.subtract(expense.getAmount());
    }

    /** Replaces an existing expense and adjusts the balance by the difference. */
    public void updateExpense(UUID id, Expense replacement) {
        Objects.requireNonNull(id, "Expense ID cannot be null");
        Objects.requireNonNull(replacement, "Replacement expense cannot be null");
        if (!id.equals(replacement.getId()))
            throw new IllegalArgumentException("Replacement must retain the original expense ID");

        int index = indexOf(id);
        if (index < 0) throw new IllegalArgumentException("Expense not found");

        Expense old = expenses.get(index);
        BigDecimal adjustedBalance = balance.add(old.getAmount()).subtract(replacement.getAmount());
        if (adjustedBalance.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalStateException("Insufficient wallet balance for the updated expense");

        expenses.set(index, replacement);
        balance = adjustedBalance;
    }

    public boolean deleteExpense(UUID id) {
        int index = indexOf(Objects.requireNonNull(id));
        if (index < 0) return false;
        Expense removed = expenses.remove(index);
        balance = balance.add(removed.getAmount());
        return true;
    }

    public void updateExpense(Expense expense) {
        updateExpense(expense.getId(), expense);
    }

    public boolean deleteExpense(Expense expense) {
        return deleteExpense(expense.getId());
    }

    public List<Category> getCategories() {
        LinkedHashSet<Category> categories = new LinkedHashSet<>(Category.defaultCategories());
        for (Expense expense : expenses) categories.add(expense.getCategory());
        return new ArrayList<>(categories);
    }

    public double getTotalSpent(YearMonth month) {
        return getMonthlySpending(month).doubleValue();
    }

    public BigDecimal getBalance() { return balance; }

    public List<Expense> getExpenses() {
        return expenses.stream()
                .sorted(Comparator.comparing(Expense::getDate).reversed())
                .toList();
    }

    public BigDecimal getMonthlySpending(YearMonth month) {
        Objects.requireNonNull(month);
        return expenses.stream()
                .filter(e -> YearMonth.from(e.getDate()).equals(month))
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Map<Category, BigDecimal> getSpendingByCategory(YearMonth month) {
        Objects.requireNonNull(month);
        Map<Category, BigDecimal> totals = new LinkedHashMap<>();
        for (Expense expense : expenses) {
            if (YearMonth.from(expense.getDate()).equals(month)) {
                totals.merge(expense.getCategory(), expense.getAmount(), BigDecimal::add);
            }
        }
        return totals;
    }

    public List<Expense> getRecentExpenses(int limit) {
        if (limit < 0) throw new IllegalArgumentException("Limit cannot be negative");
        return getExpenses().stream().limit(limit).toList();
    }

    private Expense findExpense(UUID id) {
        return expenses.stream().filter(e -> e.getId().equals(id)).findFirst().orElse(null);
    }

    private int indexOf(UUID id) {
        for (int i = 0; i < expenses.size(); i++)
            if (expenses.get(i).getId().equals(id)) return i;
        return -1;
    }

    private static BigDecimal requirePositive(BigDecimal value, String label) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException(label + " must be greater than zero");
        return value;
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String label) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException(label + " cannot be negative");
        return value;
    }
}
