package budgetplanner.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Category {
    public static final Category FOOD = new Category("Food");
    public static final Category TRANSPORT = new Category("Transport");
    public static final Category AIRTIME_AND_DATA = new Category("Airtime & Data");
    public static final Category BOOKS_AND_SUPPLIES = new Category("Books & Supplies");
    public static final Category ENTERTAINMENT = new Category("Entertainment");
    public static final Category RENT_AND_UTILITIES = new Category("Rent & Utilities");
    public static final Category OTHER = new Category("Other");

    private static final Category[] DEFAULTS = {
        FOOD, TRANSPORT, AIRTIME_AND_DATA, BOOKS_AND_SUPPLIES,
        ENTERTAINMENT, RENT_AND_UTILITIES, OTHER
    };

    private final String name;

    public Category(String name) {
        if (name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("Category name cannot be empty");
        this.name = name.trim().replace(",", ";");
    }

    public String getName() { return name; }
    public String getDisplayName() { return name; }

    public static Category[] values() { return DEFAULTS.clone(); }

    public static List<Category> defaultCategories() {
        return new ArrayList<>(List.of(DEFAULTS));
    }

    @Override
    public String toString() { return name; }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Category)) return false;
        Category category = (Category) other;
        return name.equalsIgnoreCase(category.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name.toLowerCase());
    }
}
