package budgetplanner.gui;

import budgetplanner.logic.BudgetMonitor;
import budgetplanner.model.Alert;
import budgetplanner.logic.Budget;
import budgetplanner.model.Category;
import budgetplanner.logic.Wallet;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.YearMonth;
import java.util.Locale;
import java.util.Map;
import java.math.BigDecimal;

/**
 * The Budget screen: set the total monthly limit and a limit for each category,
 * and see how much of each limit has been used.
 */
public class BudgetView {

    private final Wallet wallet;
    private final Budget budget;
    private final Runnable onChange;
    private final BudgetMonitor monitor = new BudgetMonitor();

    private final VBox root = new VBox(12);
    private final ComboBox<YearMonth> monthBox = new ComboBox<>();
    private final TextField totalField = new TextField();
    private final ComboBox<Category> categoryBox = new ComboBox<>();
    private final TextField limitField = new TextField();
    private final Label message = new Label();
    private final VBox progressBox = new VBox(10);

    private boolean refreshing = false;      // true while refresh() is filling the month list

    public BudgetView(Wallet wallet, Budget budget, Runnable onChange) {
        this.wallet = wallet;
        this.budget = budget;
        this.onChange = onChange;
        buildScreen();
        refresh();
    }

    private void buildScreen() {
        root.setPadding(new Insets(20));

        // choose the month
        monthBox.setOnAction(event -> monthChosen());
        HBox monthRow = new HBox(10, new Label("Month:"), monthBox);

        // total limit
        totalField.setPromptText("e.g. 1500");
        Button totalButton = new Button("Set total limit");
        totalButton.setOnAction(event -> setTotalLimit());
        HBox totalRow = new HBox(10, new Label("Total monthly limit:"), totalField, totalButton);

        // category limit
        limitField.setPromptText("e.g. 800");
        Button limitButton = new Button("Set category limit");
        limitButton.setOnAction(event -> setCategoryLimit());
        HBox limitRow = new HBox(10, new Label("Category limit:"), categoryBox, limitField, limitButton);

        VBox form = new VBox(10, monthRow, totalRow, limitRow, new Label("Tip: type 0 to remove a limit."));
        form.getStyleClass().add("card");

        Label progressTitle = new Label("How much of each limit is used");
        progressTitle.getStyleClass().add("section");

        root.getChildren().addAll(makeHeading("Budget"), form, message, progressTitle, progressBox);
    }

    // ------------------------------------------------------------ actions

    private void monthChosen() {
        if (refreshing || monthBox.getValue() == null) {
            return;
        }
        budget.setMonth(monthBox.getValue());
        onChange.run();
    }

    private void setTotalLimit() {
        try {
            double limit = readLimit(totalField.getText(), "total limit");
            budget.setTotalLimit(limit);
            totalField.clear();
            onChange.run();
            if (limit == 0) {
                showMessage("Total limit removed.", true);
            } else {
                showMessage("Total limit set to " + money(limit) + ".", true);
            }
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage(), false);
        }
    }

    private void setCategoryLimit() {
        try {
            Category category = requireCategory(categoryBox.getValue());
            double limit = readLimit(limitField.getText(), "limit");
            budget.setLimit(category, limit);
            limitField.clear();
            onChange.run();
            if (limit == 0) {
                showMessage("Limit for " + category + " removed.", true);
            } else {
                showMessage("Limit for " + category + " set to " + money(limit) + ".", true);
            }
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage(), false);
        }
    }


    // ------------------------------------------------------------ input checks
    // Each check throws an IllegalArgumentException with a clear message if something is wrong.
    // The button methods catch it and show the message in red.

    // A limit can be 0 (this removes the limit) but it cannot be negative.
    private double readLimit(String text, String fieldName) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter the " + fieldName + ".");
        }
        double number;
        try {
            number = Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("The " + fieldName + " must be a number, for example 25.50.");
        }
        if (Double.isNaN(number) || Double.isInfinite(number)) {
            throw new IllegalArgumentException("The " + fieldName + " must be a number, for example 25.50.");
        }
        if (number < 0) {
            throw new IllegalArgumentException("The " + fieldName + " cannot be negative.");
        }
        if (number > 1000000000) {
            throw new IllegalArgumentException("The " + fieldName + " is too large.");
        }
        return number;
    }

    private Category requireCategory(Category category) {
        if (category == null) {
            throw new IllegalArgumentException("Please choose a category.");
        }
        return category;
    }

    // Shows a message in green (good) or red (a problem).
    private void showMessage(String text, boolean good) {
        message.setText(text);
        message.getStyleClass().removeAll("ok", "error");
        if (good) {
            message.getStyleClass().add("ok");
        } else {
            message.getStyleClass().add("error");
        }
    }

    // Turns 800 into "GHS 800.00".
    private String money(double amount) {
        return "GHS " + String.format(Locale.US, "%.2f", amount);
    }

    private Label makeHeading(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("heading");
        return label;
    }

    // ------------------------------------------------------------ the two methods Main uses

    public void refresh() {
        message.setText("");                 // remove an old message when the screen is shown again
        YearMonth month = budget.getMonth();

        // month list: six months before and six months after today
        refreshing = true;
        monthBox.getItems().clear();
        YearMonth start = YearMonth.now().minusMonths(6);
        for (int i = 0; i <= 12; i++) {
            monthBox.getItems().add(start.plusMonths(i));
        }
        if (!monthBox.getItems().contains(month)) {
            monthBox.getItems().add(month);
        }
        monthBox.setValue(month);
        refreshing = false;

        // category list (keep the choice)
        Category chosen = categoryBox.getValue();
        categoryBox.getItems().setAll(wallet.getCategories());
        if (chosen != null) {
            categoryBox.setValue(chosen);
        } else {
            categoryBox.setValue(categoryBox.getItems().get(0));
        }

        // progress bars
        progressBox.getChildren().clear();
        boolean anyLimit = false;
        if (budget.getTotalLimit() > 0) {
            addProgressRow("Overall budget", null, wallet.getTotalSpent(month), budget.getTotalLimit());
            anyLimit = true;
        }
        Map<Category, BigDecimal> spending = wallet.getSpendingByCategory(month);
        for (Map.Entry<Category, BigDecimal> entry : budget.getCategoryLimits().entrySet()) {
            Category category = entry.getKey();
            double spent = 0;
            if (spending.containsKey(category)) {
                spent = spending.get(category).doubleValue();
            }
            addProgressRow(category.getName(), category, spent, entry.getValue().doubleValue());
            anyLimit = true;
        }
        if (!anyLimit) {
            progressBox.getChildren().add(new Label("No limits set yet. Set a total limit or a category limit above."));
        }
    }

    // One line: name, progress bar, "spent of limit", and a status word.
    private void addProgressRow(String name, Category category, double spent, double limit) {
        double percent = monitor.percentUsed(spent, limit);
        Alert alert = monitor.checkAmount(category, name, spent, limit);

        ProgressBar bar = new ProgressBar(Math.min(percent / 100, 1.0));
        Label status = new Label("OK");
        if (alert != null && alert.isOverBudget()) {
            status.setText("OVER BUDGET");
        } else if (alert != null) {
            status.setText("Warning");
        }

        Label nameLabel = new Label(name);
        Label info = new Label(money(spent) + " of " + money(limit)
                + " (" + String.format(Locale.US, "%.1f%%", percent) + ")");
        progressBox.getChildren().add(new HBox(10, nameLabel, bar, info, status));
    }

    public Parent getRoot() {
        return root;
    }
}
