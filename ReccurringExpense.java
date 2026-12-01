import java.time.YearMonth;
import java.time.LocalDate;

public class ReccurringExpense extends Expense {
    public enum Frequency {
        WEEKLY,
        MONTHLY,
    }

    private LocalDate startDate;
    private Frequency repeats;

    public RecurringExpense(String title, double amount, LocalDate startDate, Frequency repeats) {
        super(title, amount);
       validateRecurringFields(startDate, repeats);
        this.startDate = startDate;
        this.repeats = repeats;
    }
    public RecurringExpense(String id, String title, double amount, LocalDate startDate, Frequency repeats) {
        super(id, title, amount);
        validateRecurringFields(startDate, repeats);

        this.startDate = startDate;
        this.repeats = repeats;
    }

    private void validateRecurringFields(LocalDate startDate, Frequency repeats) {
        if (startDate == null) {
            throw new IllegalArgumentException("Start date cannot be null");
        }
        if (repeats == null) {
            throw new IllegalArgumentException("Frequency cannot be null");
        }
    }

    @Override 
    public double amountFor(YearMonth month){
        if (month==null)return 0.0;
        YearMonth startMonth = YearMonth.from(startDate);
        if(month.isBefore(startMonth)){
            return 0.0;
        }
        return getAmount();
    }
    
}
