
import java.time.LocalDate;
import java.time.YearMonth;
public class OneOffExpense extends Expense {
    
    private LocalDate date;

    public OneOffExpense(String title, double amount, LocalDate date) {
        super(title, amount);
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
