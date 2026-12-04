package budgetplanner.model;
import java.time.LocalDate;
import java.time.YearMonth;
public class OneOffExpense extends Expense {
    
    private LocalDate date;

    public OneOffExpense(String title, double amount,Category category, LocalDate date) {
        super(title, amount, category);
        if (date == null) {
            throw new IllegalArgumentException("Date cannot be null");
        }
        this.date = date;
    }
    public OneOffExpense(String id, String title, double amount, Category category, LocalDate date) {
        super(id, title, amount, category);
        if (date == null) {
            throw new IllegalArgumentException("Date cannot be null");
        }
        this.date = date;
    }

    @Override
    public double amountFor(YearMonth month) {
        if (month != null && YearMonth.from(date).equals(month)) {
            return getAmount();
        }
        return 0.0;
    }

    public LocalDate getDate() {
        return date;
    }
    public void setDate(LocalDate date) { this.date = date; }


    
}
