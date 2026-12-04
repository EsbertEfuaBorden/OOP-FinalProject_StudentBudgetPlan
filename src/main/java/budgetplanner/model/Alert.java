package budgetplanner.model;

/**
 * A message that warns the student about spending.
 * The category is null when the alert is about the overall monthly limit.
 */
public class Alert {

    /** WARNING = close to the limit (80%). OVER_BUDGET = above the limit. */
    public enum Level {
        WARNING,
        OVER_BUDGET
    }

    private final Category category;
    private final String message;
    private final Level level;

    public Alert(Category category, String message, Level level) {
        this.category = category;
        this.message = message;
        this.level = level;
    }

    /** A normal warning. */
    public Alert(Category category, String message) {
        this(category, message, Level.WARNING);
    }

    public Category getCategory() {
        return category;
    }

    public String getMessage() {
        return message;
    }

    public Level getLevel() {
        return level;
    }

    public boolean isOverBudget() {
        return level == Level.OVER_BUDGET;
    }

    @Override
    public String toString() {
        return message;
    }
}
