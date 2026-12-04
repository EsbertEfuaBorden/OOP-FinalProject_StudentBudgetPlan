package budgetplanner.model;

public class Alert {
    public enum Level { INFO, WARNING, DANGER, OVER_BUDGET }

    private final Category category;
    private final String title;
    private final String message;
    private final Level level;

    public Alert(Category category, String message, Level level) {
        this(category == null ? "Budget alert" : category.getDisplayName(),
             category, message, level);
    }

    public Alert(Category category, String message) {
        this(category, message, Level.WARNING);
    }

    public Alert(String title, String message, Level level) {
        this(title, null, message, level);
    }

    public Alert(String title, String message) {
        this(title, null, message, Level.WARNING);
    }

    private Alert(String title, Category category, String message, Level level) {
        this.title = title;
        this.category = category;
        this.message = message;
        this.level = level == null ? Level.INFO : level;
    }

    public Category getCategory() { return category; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public Level getLevel() { return level; }

    public boolean isOverBudget() {
        return level == Level.DANGER || level == Level.OVER_BUDGET;
    }

    @Override
    public String toString() {
        return level + ": " + title + " - " + message;
    }
}
