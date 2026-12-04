package budgetplanner.model;
import java.time.YearMonth;
import java.time.LocalDate;

public class ReccurringExpense extends Expense {
    public enum Frequency {
        WEEKLY,
        MONTHLY,
    }

    private LocalDate startDate;
    private Frequency repeats;

    public ReccurringExpense(String title, double amount, Category category, LocalDate startDate, Frequency repeats) {
        super(title, amount, category);
        validateRecurringFields(startDate, repeats);
        this.startDate = startDate;
        this.repeats = repeats;
    }
    public ReccurringExpense(String id, String title, double amount, Category category, LocalDate startDate, Frequency repeats) {
        super(id, title, amount, category);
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
        if (repeats==Frequency.MONTHLY){
            return getAmount();
        }

        LocalDate monthStart = month.atDay(1);
        LocalDate monthEnd = month.atEndOfMonth();

        LocalDate occurrence = startDate;
        while (occurrence.isBefore(monthStart)) {
            occurrence = occurrence.plusWeeks(1);
        }
        
        int count = 0;
        while (!occurrence.isAfter(monthEnd)) {
            count++;
            occurrence = occurrence.plusWeeks(1);
        }
        return count * getAmount();
    }
    public LocalDate getStartDate() {
        return startDate;
    }
    public void setStartDate(LocalDate startDate) {
        if (startDate == null) {
            throw new IllegalArgumentException("Start date cannot be null");
        }
        this.startDate = startDate;
    }
    public Frequency getRepeats() {
        return repeats;
    }
    public void setRepeats(Frequency repeats) {
        if (repeats == null) {
            throw new IllegalArgumentException("Frequency cannot be null");
        }
        this.repeats = repeats;
    }
    
}
