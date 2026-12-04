package budgetplanner.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

public class OneOffExpense extends Expense {

    public OneOffExpense(String title, BigDecimal amount, LocalDate date, Category category) {
        super(title, amount, category, date);
    }

    public OneOffExpense(String title, double amount, Category category, LocalDate date) {
        super(title, BigDecimal.valueOf(amount), category, date);
    }

    public OneOffExpense(String title, double amount, LocalDate date) {
        super(title, BigDecimal.valueOf(amount), Category.OTHER, date);
    }

    @Override
    public double amountFor(YearMonth month) {
        return month != null && YearMonth.from(getDate()).equals(month)
                ? getAmount().doubleValue() : 0.0;
    }
}
