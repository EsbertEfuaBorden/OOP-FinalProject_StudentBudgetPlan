package budgetplanner.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A spending category such as Food or Transport.
 * Two categories are the same if their names match (capital letters do not matter).
 */
public class Category {

    private final String name;

    public Category(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }
        // Commas are replaced so that the CSV data file stays correct.
        this.name = name.trim().replace(",", ";");
    }

    public String getName() {
        return name;
    }

    /** The categories every student starts with. */
    public static List<Category> defaultCategories() {
        List<Category> list = new ArrayList<>();
        list.add(new Category("Food"));
        list.add(new Category("Transport"));
        list.add(new Category("Airtime & Data"));
        list.add(new Category("Books & Supplies"));
        list.add(new Category("Entertainment"));
        list.add(new Category("Rent & Utilities"));
        list.add(new Category("Other"));
        return list;
    }

    // equals and hashCode let a Category be used as a key in a HashMap.
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Category)) {
            return false;
        }
        Category otherCategory = (Category) other;
        return name.equalsIgnoreCase(otherCategory.name);
    }

    @Override
    public int hashCode() {
        return name.toLowerCase().hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
