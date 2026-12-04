package budgetplanner.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

public abstract class Expense {
    private UUID id;
    private String title;
    private BigDecimal amount;
    private Category category;
    private LocalDate date;

    public Expense(String title, BigDecimal amount, Category category, LocalDate date) {
        this(UUID.randomUUID(), title, amount, category, date);
    }

    public Expense(UUID id, String title, BigDecimal amount, Category category, LocalDate date) {
        setId(id);
        setTitle(title);
        setAmount(amount);
        setCategory(category);
        setDate(date);
    }

    public Expense(String id, String title, double amount) {
        this(UUID.fromString(id), title, BigDecimal.valueOf(amount), Category.OTHER, LocalDate.now());
    }

    public Expense(String title, double amount) {
        this(UUID.randomUUID(), title, BigDecimal.valueOf(amount), Category.OTHER, LocalDate.now());
    }

    public abstract double amountFor(YearMonth month);

    public UUID getId() { return id; }
    public void setId(UUID id) {
        if (id == null) throw new IllegalArgumentException("ID cannot be null");
        this.id = id;
    }

    public String getTitle() { return title; }
    public String getDescription() { return title; }

    public void setTitle(String title) {
        if (title == null || title.trim().isEmpty())
            throw new IllegalArgumentException("Title cannot be empty");
        this.title = title.trim();
    }

    public BigDecimal getAmount() { return amount; }

    public void setAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Amount must be greater than zero");
        this.amount = amount;
    }

    public void setAmount(double amount) {
        setAmount(BigDecimal.valueOf(amount));
    }

    public Category getCategory() { return category; }
    public void setCategory(Category category) {
        if (category == null) throw new IllegalArgumentException("Category cannot be null");
        this.category = category;
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) {
        if (date == null) throw new IllegalArgumentException("Date cannot be null");
        this.date = date;
    }

    public String getTypeName() {
        return this instanceof RecurringExpense ? "Recurring" : "One-off";
    }
}
