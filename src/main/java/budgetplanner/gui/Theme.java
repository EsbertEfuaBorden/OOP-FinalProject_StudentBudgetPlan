package budgetplanner.gui;

import budgetplanner.model.Alert;
import budgetplanner.model.Category;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;

/** Colours, number/date formatting and input parsing shared by every screen. */
public final class Theme {
    private Theme() {}

    public static final String CURRENCY = "GH₵";

    public static final String BLUE = "#2563EB";
    public static final String GREEN = "#16A34A";
    public static final String RED = "#DC2626";
    public static final String AMBER = "#D97706";
    public static final String SLATE = "#64748B";

    // One fixed colour per default category, so "Food" is the same colour everywhere.
    private static final String[] DEFAULT_COLORS = {
        "#F97316", "#3B82F6", "#8B5CF6", "#14B8A6", "#EC4899", "#F59E0B", "#64748B"
    };
    private static final String[] EXTRA_COLORS = {
        "#06B6D4", "#84CC16", "#EF4444", "#A855F7", "#0EA5E9"
    };

    public static String colorOf(Category category) {
        Category[] defaults = Category.values();
        for (int i = 0; i < defaults.length; i++) {
            if (defaults[i].equals(category)) return DEFAULT_COLORS[i];
        }
        return EXTRA_COLORS[Math.floorMod(category.getName().toLowerCase().hashCode(), EXTRA_COLORS.length)];
    }

    /** Status class for a "percent of limit used" value: ok, warn or over. */
    public static String statusOf(double percent) {
        if (percent > 100) return "over";
        if (percent >= 80) return "warn";
        return "ok";
    }

    public static String statusColor(String status) {
        switch (status) {
            case "over": return RED;
            case "warn": return AMBER;
            default: return GREEN;
        }
    }

    /** {background, text} colours for an alert level. */
    public static String[] alertColors(Alert.Level level) {
        switch (level) {
            case DANGER:
            case OVER_BUDGET: return new String[]{"#FEE2E2", "#B91C1C"};
            case WARNING:     return new String[]{"#FEF3C7", "#92400E"};
            default:          return new String[]{"#DCFCE7", "#166534"};
        }
    }

    // ------------------------------------------------------------ formatting

    public static String money(BigDecimal value) {
        BigDecimal v = value.setScale(2, RoundingMode.HALF_UP);
        String text = String.format(Locale.US, "%,.2f", v.abs());
        return (v.signum() < 0 ? "-" : "") + CURRENCY + text;
    }

    public static String money(double value) {
        return money(BigDecimal.valueOf(value));
    }

    public static String shortMonth(YearMonth m) {
        return m.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + String.format("%02d", m.getYear() % 100);
    }

    public static String longMonth(YearMonth m) {
        return m.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + m.getYear();
    }

    // ------------------------------------------------------------ parsing

    /**
     * Reads an amount typed by the user. Accepts "1,250.50", "GH₵25" or "GHS 25".
     * Throws IllegalArgumentException with a friendly message when it is not valid.
     */
    public static BigDecimal parseMoney(String text, String fieldName, boolean allowZero) {
        String cleaned = text == null ? "" : text.trim()
                .replace(",", "").replace(CURRENCY, "").replace("₵", "")
                .replace("GHS", "").replace("ghs", "").trim();
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("Please enter the " + fieldName + ".");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("The " + fieldName + " must be a number, for example 25.50.");
        }
        value = value.setScale(2, RoundingMode.HALF_UP);
        if (value.signum() < 0) {
            throw new IllegalArgumentException("The " + fieldName + " cannot be negative.");
        }
        if (value.signum() == 0 && !allowZero) {
            throw new IllegalArgumentException("The " + fieldName + " must be more than 0.");
        }
        if (value.compareTo(new BigDecimal("1000000000")) > 0) {
            throw new IllegalArgumentException("The " + fieldName + " is too large.");
        }
        return value;
    }

    public static String stylesheet() {
        return Theme.class.getResource("/budgetplanner/styles.css").toExternalForm();
    }
}
