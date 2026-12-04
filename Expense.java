package budgetplanner.model;
import java.time.YearMonth;
import java.util.UUID;
abstract class Expense{


    private final String id;
    private String title;
    private double amount;
    private Category category;

    public Expense(String title, double amount,Category category){
        this(UUID.randomUUID().toString(), title, amount,category);
    }
    public Expense (String id, String title, double amount, Category category){
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title cannot be null or empty");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount has to be greater than 0");
        }
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.category = category;
    }
    public abstract double amountFor(YearMonth month);
    public String getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public Category getCategory() { return category; }
}