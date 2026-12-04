package budgetplanner.gui;

import budgetplanner.model.Category;
import budgetplanner.model.Expense;
import budgetplanner.model.OneOffExpense;
import budgetplanner.model.RecurringExpense;
import budgetplanner.model.Wallet;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The Expenses screen: a form to add (or edit) an expense and a table of all expenses.
 * Note: this class uses the JavaFX Alert dialog with its full name,
 * because our own model class is also called Alert.
 */
public class ExpensesView {

    private static final String ONE_OFF = "One-off";
    private static final String RECURRING = "Recurring";

    private final Wallet wallet;
    private final Runnable onChange;

    private final VBox root = new VBox(12);
    private final TextField titleField = new TextField();
    private final TextField amountField = new TextField();
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final ComboBox<Category> categoryBox = new ComboBox<>();
    private final ComboBox<String> typeBox = new ComboBox<>();
    private final ComboBox<RecurringExpense.Frequency> frequencyBox = new ComboBox<>();
    private final Button saveButton = new Button("Add expense");
    private final Label message = new Label();
    private final TableView<Expense> table = new TableView<>();

    private Expense editing = null;          // the expense being edited, or null when adding

    public ExpensesView(Wallet wallet, Runnable onChange) {
        this.wallet = wallet;
        this.onChange = onChange;
        buildScreen();
        refresh();
    }

    // ------------------------------------------------------------ building the screen

    private void buildScreen() {
        root.setPadding(new Insets(20));

        titleField.setPromptText("e.g. Lunch at the canteen");
        amountField.setPromptText("e.g. 25.50");
        datePicker.setEditable(false);                       // the date is chosen from the calendar
        typeBox.getItems().addAll(ONE_OFF, RECURRING);
        typeBox.setValue(ONE_OFF);
        frequencyBox.getItems().addAll(RecurringExpense.Frequency.values());
        frequencyBox.setValue(RecurringExpense.Frequency.MONTHLY);
        frequencyBox.setDisable(true);                       // only used for recurring expenses
        typeBox.setOnAction(event -> typeChanged());

        // the form
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.addRow(0, new Label("Title"), titleField, new Label("Amount"), amountField);
        form.addRow(1, new Label("Type"), typeBox, new Label("Repeats"), frequencyBox);
        form.addRow(2, new Label("Date"), datePicker, new Label("Category"), categoryBox);
        form.getStyleClass().add("card");

        saveButton.setOnAction(event -> saveExpense());
        Button editButton = new Button("Edit selected");
        editButton.setOnAction(event -> startEditing());
        Button deleteButton = new Button("Delete selected");
        deleteButton.setOnAction(event -> deleteSelected());
        HBox buttons = new HBox(10, saveButton, editButton, deleteButton);

        buildTable();

        root.getChildren().addAll(makeHeading("Expenses"), form, buttons, message, table);
        VBox.setVgrow(table, Priority.ALWAYS);
    }

    private void buildTable() {
        TableColumn<Expense, String> titleColumn = new TableColumn<>("Title");
        titleColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTitle()));
        titleColumn.setPrefWidth(230);

        TableColumn<Expense, String> amountColumn = new TableColumn<>("Amount");
        amountColumn.setCellValueFactory(cell -> new SimpleStringProperty(money(cell.getValue().getAmount())));
        amountColumn.setPrefWidth(110);

        TableColumn<Expense, String> dateColumn = new TableColumn<>("Date");
        dateColumn.setCellValueFactory(cell -> new SimpleStringProperty(dateOf(cell.getValue()).toString()));
        dateColumn.setPrefWidth(110);

        TableColumn<Expense, String> categoryColumn = new TableColumn<>("Category");
        categoryColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getCategory().getName()));
        categoryColumn.setPrefWidth(150);

        TableColumn<Expense, String> typeColumn = new TableColumn<>("Type");
        typeColumn.setCellValueFactory(cell -> new SimpleStringProperty(typeOf(cell.getValue())));
        typeColumn.setPrefWidth(160);

        table.getColumns().add(titleColumn);
        table.getColumns().add(amountColumn);
        table.getColumns().add(dateColumn);
        table.getColumns().add(categoryColumn);
        table.getColumns().add(typeColumn);
        table.setPlaceholder(new Label("No expenses yet."));
    }

    // ------------------------------------------------------------ actions

    // Only recurring expenses need the "Repeats" box (their date is the start date).
    private void typeChanged() {
        boolean recurring = RECURRING.equals(typeBox.getValue());
        frequencyBox.setDisable(!recurring);
    }

    // Reads the form, checks it, and makes an expense. Throws IllegalArgumentException if wrong.
    // If id is null a new expense gets a new id. When editing, the old id is kept.
    private Expense readForm(String id) {
        String title = requireText(titleField.getText(), "title");
        double amount = readAmount(amountField.getText(), "amount");
        LocalDate date = requireDate(datePicker.getValue());
        Category category = requireCategory(categoryBox.getValue());

        if (RECURRING.equals(typeBox.getValue())) {
            if (id == null) {
                return new RecurringExpense(title, amount, category, date, frequencyBox.getValue());
            }
            return new RecurringExpense(id, title, amount, category, date, frequencyBox.getValue());
        }
        if (id == null) {
            return new OneOffExpense(title, amount, category, date);
        }
        return new OneOffExpense(id, title, amount, category, date);
    }

    private void saveExpense() {
        try {
            String text;
            if (editing == null) {
                wallet.addExpense(readForm(null));
                text = "Expense added.";
            } else {
                Expense expense = readForm(editing.getId());     // same id, so it replaces the old one
                wallet.updateExpense(expense);
                text = "Expense updated.";
            }
            clearForm();
            onChange.run();
            showMessage(text, true);
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage(), false);
        }
    }

    private void startEditing() {
        Expense selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showMessage("Click an expense in the table first.", false);
            return;
        }
        editing = selected;
        titleField.setText(selected.getTitle());
        amountField.setText(String.format(Locale.US, "%.2f", selected.getAmount()));
        datePicker.setValue(dateOf(selected));
        categoryBox.setValue(selected.getCategory());
        if (selected instanceof RecurringExpense) {
            typeBox.setValue(RECURRING);
            frequencyBox.setValue(((RecurringExpense) selected).getRepeats());
        } else {
            typeBox.setValue(ONE_OFF);
        }
        typeChanged();
        saveButton.setText("Save changes");
        showMessage("Change the details, then click Save changes.", true);
    }

    private void stopEditing() {
        editing = null;
        saveButton.setText("Add expense");
        clearForm();
        message.setText("");
    }

    private void deleteSelected() {
        Expense selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showMessage("Click an expense in the table first.", false);
            return;
        }
        javafx.scene.control.Alert question = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.CONFIRMATION,
                "Delete \"" + selected.getTitle() + "\"?", ButtonType.YES, ButtonType.NO);
        question.setHeaderText(null);
        Optional<ButtonType> answer = question.showAndWait();
        if (answer.isPresent() && answer.get() == ButtonType.YES) {
            try {
                wallet.deleteExpense(selected);
                if (editing != null && editing.getId().equals(selected.getId())) {
                    stopEditing();
                }
                onChange.run();
                showMessage("Expense deleted.", true);
            } catch (IllegalArgumentException e) {
                showMessage(e.getMessage(), false);
            }
        }
    }

    private void clearForm() {
        titleField.clear();
        amountField.clear();
        datePicker.setValue(LocalDate.now());
        typeBox.setValue(ONE_OFF);
        typeChanged();
    }

    // ------------------------------------------------------------ input checks
    // Each check throws an IllegalArgumentException with a clear message if something is wrong.
    // saveExpense() catches it and shows the message in red.

    private String requireText(String text, String fieldName) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter the " + fieldName + ".");
        }
        return text.trim();
    }

    private double readAmount(String text, String fieldName) {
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
        if (number <= 0) {
            throw new IllegalArgumentException("The " + fieldName + " must be more than 0.");
        }
        if (number > 1000000000) {
            throw new IllegalArgumentException("The " + fieldName + " is too large.");
        }
        return number;
    }

    private LocalDate requireDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("Please choose a date.");
        }
        return date;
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

    // The date is stored in the two expense types, so we ask the right one.
    private LocalDate dateOf(Expense expense) {
        if (expense instanceof RecurringExpense) {
            return ((RecurringExpense) expense).getStartDate();
        }
        return ((OneOffExpense) expense).getDate();
    }

    // The words shown in the Type column.
    private String typeOf(Expense expense) {
        if (expense instanceof RecurringExpense) {
            return RECURRING + " (" + ((RecurringExpense) expense).getRepeats() + ")";
        }
        return ONE_OFF;
    }

    private Label makeHeading(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("heading");
        return label;
    }

    // ------------------------------------------------------------ the two methods Main uses

    public void refresh() {
        message.setText("");                 // remove an old message when the screen is shown again
        // keep the chosen category when the list is rebuilt
        Category chosen = categoryBox.getValue();
        categoryBox.getItems().setAll(wallet.getCategories());
        if (chosen != null) {
            categoryBox.setValue(chosen);
        } else if (!categoryBox.getItems().isEmpty()) {
            categoryBox.setValue(categoryBox.getItems().get(0));
        }

        // newest expenses first (we sort a copy, so the Wallet's own list is not changed)
        List<Expense> sorted = new ArrayList<>(wallet.getExpenses());
        sorted.sort(Comparator.comparing(this::dateOf).reversed());
        table.getItems().setAll(sorted);
    }

    public Parent getRoot() {
        return root;
    }
}
