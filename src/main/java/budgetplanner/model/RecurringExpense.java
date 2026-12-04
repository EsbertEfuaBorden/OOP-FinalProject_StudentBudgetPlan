package budgetplanner.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

public class RecurringExpense extends Expense {
    public enum Frequency { WEEKLY, MONTHLY }

    private Frequency frequency;

    public RecurringExpense(String title, double amount, LocalDate date, Frequency frequency) {
        this(title, amount, Category.OTHER, date, frequency);
    }

    public RecurringExpense(String title, double amount, Category category,
                            LocalDate date, Frequency frequency) {
        super(title, BigDecimal.valueOf(amount), category, date);
        setFrequency(frequency);
    }

    public RecurringExpense(String id, String title, double amount,
                            LocalDate date, Frequency frequency) {
        super(id, title, amount);
        setDate(date);
        setFrequency(frequency);
    }

    public Frequency getFrequency() { return frequency; }
    public Frequency getRepeats() { return frequency; }

    private void setFrequency(Frequency frequency) {
        if (frequency == null) throw new IllegalArgumentException("Frequency cannot be null");
        this.frequency = frequency;
    }

    @Override
    public double amountFor(YearMonth month) {
        if (month == null || month.isBefore(YearMonth.from(getDate()))) return 0.0;
        return getAmount().doubleValue();
    }
}
