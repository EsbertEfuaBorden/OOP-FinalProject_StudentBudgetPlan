package budgetplanner.gui;

import budgetplanner.model.Category;
import budgetplanner.model.Expense;
import budgetplanner.model.OneOffExpense;
import budgetplanner.model.RecurringExpense;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Locale;

/**
 * Add, edit, delete, search and filter expenses. It shares the month and the data
 * with every other screen through the AppContext, so changes appear everywhere.
 */
public class ExpensesView {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final Category ALL = new Category("All categories");
    private static final String THIS_MONTH = "Selected month";
    private static final String ALL_TIME = "All time";

    private final AppContext ctx;
    private final VBox root = new VBox(16);

    // form
    private final Label formTitle = Widgets.label("Add an expense", "card-title");
    private final TextField titleField = new TextField();
    private final TextField amountField = new TextField();
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final ComboBox<Category> categoryBox = new ComboBox<>();
    private final ToggleButton oneOffButton = new ToggleButton("One-off");
    private final ToggleButton recurringButton = new ToggleButton("Recurring");
    private final ComboBox<RecurringExpense.Frequency> frequencyBox = new ComboBox<>();
    private final Button saveButton = new Button("Add expense");
    private final Button cancelButton = new Button("Cancel");
    private final Label walletHint = Widgets.label("", "hint");
    private final Label budgetHint = Widgets.label("", "hint");
    private final Label message = Widgets.label("", "form-message");
    private final Hyperlink addMoneyLink = new Hyperlink("Add money to wallet");
    private final VBox formCard = new VBox(12);

    // table
    private final TableView<Expense> table = new TableView<>();
    private final ObservableList<Expense> master = FXCollections.observableArrayList();
    private final FilteredList<Expense> filtered = new FilteredList<>(master, e -> true);
    private final TextField searchField = new TextField();
    private final ComboBox<Category> filterBox = new ComboBox<>();
    private final ComboBox<String> scopeBox = new ComboBox<>();
    private final Label summaryLabel = Widgets.label("", "muted");
    private final Button editButton = new Button("Edit");
    private final Button deleteButton = new Button("Delete");

    private Expense editing = null;
    private boolean loading = false;

    public ExpensesView(AppContext ctx) {
        this.ctx = ctx;
        root.setPadding(new Insets(24));
        root.getStyleClass().add("page");
        buildForm();
        buildTable();
        VBox tableCard = buildTableCard();
        root.getChildren().addAll(formCard, tableCard);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        ctx.setNewExpenseHandler(this::focusForm);
        ctx.setExpenseFilterHandler(this::applyExternalFilter);
        refresh();
    }

    public Parent getRoot() { return root; }

    // ------------------------------------------------------------ building

    private void buildForm() {
        titleField.setPromptText("e.g. Lunch at the canteen");
        amountField.setPromptText("0.00");
        datePicker.setEditable(true);
        datePicker.setMaxWidth(Double.MAX_VALUE);
        categoryBox.setMaxWidth(Double.MAX_VALUE);
        categoryBox.setCellFactory(list -> categoryCell());
        categoryBox.setButtonCell(categoryCell());
        frequencyBox.getItems().addAll(RecurringExpense.Frequency.values());
        frequencyBox.setValue(RecurringExpense.Frequency.MONTHLY);
        frequencyBox.setMaxWidth(Double.MAX_VALUE);

        ToggleGroup typeGroup = new ToggleGroup();
        oneOffButton.setToggleGroup(typeGroup);
        recurringButton.setToggleGroup(typeGroup);
        oneOffButton.setSelected(true);
        oneOffButton.getStyleClass().addAll("segment", "segment-left");
        recurringButton.getStyleClass().addAll("segment", "segment-right");
        oneOffButton.setMaxWidth(Double.MAX_VALUE);
        recurringButton.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(oneOffButton, Priority.ALWAYS);
        HBox.setHgrow(recurringButton, Priority.ALWAYS);
        typeGroup.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) a.setSelected(true);          // one of the two must always stay selected
        });
        HBox typeBox = new HBox(oneOffButton, recurringButton);

        VBox repeatsField = field("Repeats", frequencyBox);
        repeatsField.visibleProperty().bind(recurringButton.selectedProperty());
        repeatsField.managedProperty().bind(recurringButton.selectedProperty());

        saveButton.getStyleClass().add("primary");
        saveButton.setDefaultButton(false);
        saveButton.setOnAction(e -> save());
        cancelButton.getStyleClass().add("ghost");
        cancelButton.setOnAction(e -> stopEditing());
        cancelButton.setVisible(false);
        cancelButton.setManaged(false);
        HBox buttons = new HBox(8, cancelButton, saveButton);
        buttons.setAlignment(Pos.BOTTOM_RIGHT);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(25);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }
        VBox titleBox = field("Title", titleField);
        grid.add(titleBox, 0, 0, 2, 1);
        grid.add(field("Amount (" + Theme.CURRENCY + ")", amountField), 2, 0);
        grid.add(field("Date", datePicker), 3, 0);
        grid.add(field("Category", categoryBox), 0, 1);
        grid.add(field("Type", typeBox), 1, 1);
        grid.add(repeatsField, 2, 1);
        grid.add(buttons, 3, 1);
        GridPane.setValignment(buttons, javafx.geometry.VPos.BOTTOM);

        addMoneyLink.setOnAction(e -> ctx.requestAddMoney());
        addMoneyLink.setVisible(false);
        addMoneyLink.setManaged(false);
        HBox messageRow = new HBox(10, message, addMoneyLink);
        messageRow.setAlignment(Pos.CENTER_LEFT);
        HBox hints = new HBox(18, walletHint, budgetHint);

        formCard.getChildren().addAll(formTitle, grid, hints, messageRow);
        formCard.getStyleClass().add("card");

        // Enter saves, Escape cancels an edit
        titleField.setOnAction(e -> save());
        amountField.setOnAction(e -> save());
        root.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE && editing != null) stopEditing();
        });

        // live hints
        amountField.textProperty().addListener((o, a, b) -> updateHints());
        datePicker.valueProperty().addListener((o, a, b) -> updateHints());
        categoryBox.valueProperty().addListener((o, a, b) -> updateHints());
    }

    private VBox field(String label, Node control) {
        VBox box = new VBox(4, Widgets.label(label, "field-label"), control);
        return box;
    }

    private ListCell<Category> categoryCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Category item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(item.getDisplayName());
                    setGraphic(item == ALL ? null : Widgets.dot(Theme.colorOf(item), 5));
                }
            }
        };
    }

    private void buildTable() {
        TableColumn<Expense, Expense> categoryColumn = new TableColumn<>("Category");
        categoryColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        categoryColumn.setComparator(Comparator.comparing(e -> e.getCategory().getName()));
        categoryColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Expense item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : Widgets.categoryChip(item.getCategory()));
            }
        });
        categoryColumn.setPrefWidth(170);

        TableColumn<Expense, String> titleColumn = new TableColumn<>("Title");
        titleColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTitle()));
        titleColumn.setPrefWidth(260);

        TableColumn<Expense, LocalDate> dateColumn = new TableColumn<>("Date");
        dateColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getDate()));
        dateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(DATE));
            }
        });
        dateColumn.setPrefWidth(120);

        TableColumn<Expense, String> typeColumn = new TableColumn<>("Type");
        typeColumn.setCellValueFactory(c -> {
            Expense e = c.getValue();
            String text = e instanceof RecurringExpense
                    ? "Recurring · " + capitalise(((RecurringExpense) e).getFrequency().name())
                    : "One-off";
            return new ReadOnlyObjectWrapper<>(text);
        });
        typeColumn.setPrefWidth(140);

        TableColumn<Expense, BigDecimal> amountColumn = new TableColumn<>("Amount");
        amountColumn.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getAmount()));
        amountColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : Theme.money(item));
                setAlignment(Pos.CENTER_RIGHT);
                getStyleClass().remove("amount-cell");
                if (!empty) getStyleClass().add("amount-cell");
            }
        });
        amountColumn.setPrefWidth(130);

        table.getColumns().add(categoryColumn);
        table.getColumns().add(titleColumn);
        table.getColumns().add(dateColumn);
        table.getColumns().add(typeColumn);
        table.getColumns().add(amountColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setMinHeight(300);
        table.setPlaceholder(Widgets.label("No expenses match. Try another month or clear the filters.", "muted"));

        SortedList<Expense> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        dateColumn.setSortType(TableColumn.SortType.DESCENDING);
        table.getSortOrder().add(dateColumn);

        // double-click to edit, right-click for a menu
        table.setRowFactory(tv -> {
            TableRow<Expense> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) startEditing(row.getItem());
            });
            MenuItem edit = new MenuItem("Edit");
            edit.setOnAction(e -> startEditing(row.getItem()));
            MenuItem delete = new MenuItem("Delete");
            delete.setOnAction(e -> deleteExpense(row.getItem()));
            ContextMenu menu = new ContextMenu(edit, delete);
            row.contextMenuProperty().bind(javafx.beans.binding.Bindings
                    .when(row.emptyProperty()).then((ContextMenu) null).otherwise(menu));
            return row;
        });
        table.setOnKeyPressed(e -> {
            Expense selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) deleteExpense(selected);
            if (e.getCode() == KeyCode.ENTER) startEditing(selected);
        });

        editButton.getStyleClass().add("ghost");
        deleteButton.getStyleClass().addAll("ghost", "danger-text");
        editButton.setDisable(true);
        deleteButton.setDisable(true);
        editButton.setOnAction(e -> startEditing(table.getSelectionModel().getSelectedItem()));
        deleteButton.setOnAction(e -> deleteExpense(table.getSelectionModel().getSelectedItem()));
        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            editButton.setDisable(b == null);
            deleteButton.setDisable(b == null);
        });
    }

    private VBox buildTableCard() {
        searchField.setPromptText("Search title or category…");
        searchField.setPrefWidth(240);
        filterBox.setCellFactory(list -> categoryCell());
        filterBox.setButtonCell(categoryCell());
        scopeBox.getItems().addAll(THIS_MONTH, ALL_TIME);
        scopeBox.setValue(THIS_MONTH);

        searchField.textProperty().addListener((o, a, b) -> applyFilter());
        filterBox.valueProperty().addListener((o, a, b) -> applyFilter());
        scopeBox.valueProperty().addListener((o, a, b) -> applyFilter());

        HBox tools = new HBox(10, searchField, filterBox, scopeBox, Widgets.spacer(), editButton, deleteButton);
        tools.setAlignment(Pos.CENTER_LEFT);

        VBox card = Widgets.card("Your expenses", summaryLabel, tools, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        card.getChildren().add(Widgets.label("Tip: double-click a row to edit it, or select it and press Delete.", "muted-small"));
        return card;
    }

    // ------------------------------------------------------------ filtering

    private void applyFilter() {
        if (loading) return;
        YearMonth month = ctx.getMonth();
        boolean monthOnly = THIS_MONTH.equals(scopeBox.getValue());
        Category category = filterBox.getValue();
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();

        filtered.setPredicate(e -> {
            if (monthOnly && !YearMonth.from(e.getDate()).equals(month)) return false;
            if (category != null && category != ALL && !category.equals(e.getCategory())) return false;
            return query.isEmpty()
                    || e.getTitle().toLowerCase().contains(query)
                    || e.getCategory().getName().toLowerCase().contains(query);
        });

        BigDecimal total = BigDecimal.ZERO;
        for (Expense e : filtered) total = total.add(e.getAmount());
        String scope = monthOnly ? Theme.longMonth(month) : "all time";
        summaryLabel.setText(filtered.size() + (filtered.size() == 1 ? " expense" : " expenses")
                + " · " + Theme.money(total) + " · " + scope);
    }

    /** Called when another screen (e.g. a Dashboard pie slice) wants a category pre-selected. */
    private void applyExternalFilter(Category category) {
        loading = true;
        scopeBox.setValue(THIS_MONTH);
        searchField.clear();
        filterBox.setValue(category == null ? ALL : category);
        loading = false;
        applyFilter();
    }

    private void focusForm() {
        if (editing != null) stopEditing();
        titleField.requestFocus();
    }

    // ------------------------------------------------------------ actions

    private Expense readForm() {
        String title = titleField.getText() == null ? "" : titleField.getText().trim();
        if (title.isEmpty()) throw new IllegalArgumentException("Please enter a title.");
        BigDecimal amount = Theme.parseMoney(amountField.getText(), "amount", false);
        LocalDate date = readDate();
        Category category = categoryBox.getValue();
        if (category == null) throw new IllegalArgumentException("Please choose a category.");

        if (recurringButton.isSelected()) {
            return new RecurringExpense(title, amount.doubleValue(), category, date, frequencyBox.getValue());
        }
        return new OneOffExpense(title, amount, date, category);
    }

    private LocalDate readDate() {
        // the user may have typed a date; commit it before reading
        try {
            String text = datePicker.getEditor().getText();
            if (text != null && !text.isBlank()) {
                datePicker.setValue(datePicker.getConverter().fromString(text));
            }
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("That date isn't valid. Pick one from the calendar.");
        }
        if (datePicker.getValue() == null) throw new IllegalArgumentException("Please choose a date.");
        return datePicker.getValue();
    }

    private void save() {
        try {
            Expense expense = readForm();
            boolean wasEditing = editing != null;
            if (wasEditing) {
                expense.setId(editing.getId());          // same id, so it replaces the old one
                ctx.wallet.updateExpense(expense);
            } else {
                ctx.wallet.addExpense(expense);
            }
            stopEditing();
            ctx.fireChange();
            announce(expense, wasEditing);
            titleField.requestFocus();
        } catch (IllegalStateException e) {
            showError("Not enough money in your wallet (" + Theme.money(availableBalance())
                    + " available).", true);
        } catch (IllegalArgumentException e) {
            showError(e.getMessage(), false);
        }
    }

    /** Confirms the save and warns right away if the expense pushed a limit over. */
    private void announce(Expense expense, boolean wasEditing) {
        YearMonth month = YearMonth.from(expense.getDate());
        String text = wasEditing ? "Expense updated." : "Expense added.";
        if (!month.equals(ctx.getMonth())) text += " It is in " + Theme.longMonth(month) + ".";

        BigDecimal catLeft = ctx.budget.getRemainingCategoryBudget(expense.getCategory(), month, ctx.wallet);
        boolean catLimited = ctx.budget.getCategoryLimit(expense.getCategory()).signum() > 0;
        BigDecimal totalLeft = ctx.budget.getRemainingBudget(month, ctx.wallet);
        boolean totalLimited = ctx.budget.getMonthlyLimit().signum() > 0;

        if (totalLimited && totalLeft.signum() < 0) {
            ctx.toast("Over your monthly budget by " + Theme.money(totalLeft.negate()) + " in " + Theme.longMonth(month) + ".",
                    AppContext.ToastKind.WARN);
        } else if (catLimited && catLeft.signum() < 0) {
            ctx.toast(expense.getCategory().getDisplayName() + " is over its limit by "
                    + Theme.money(catLeft.negate()) + ".", AppContext.ToastKind.WARN);
        } else {
            ctx.toast(text, AppContext.ToastKind.OK);
        }
    }

    private void startEditing(Expense expense) {
        if (expense == null) return;
        editing = expense;
        titleField.setText(expense.getTitle());
        amountField.setText(expense.getAmount().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
        datePicker.setValue(expense.getDate());
        categoryBox.setValue(expense.getCategory());
        if (expense instanceof RecurringExpense) {
            recurringButton.setSelected(true);
            frequencyBox.setValue(((RecurringExpense) expense).getFrequency());
        } else {
            oneOffButton.setSelected(true);
        }
        formTitle.setText("Edit expense");
        saveButton.setText("Save changes");
        cancelButton.setVisible(true);
        cancelButton.setManaged(true);
        formCard.getStyleClass().add("editing");
        clearMessage();
        updateHints();
        titleField.requestFocus();
        titleField.selectAll();
    }

    private void stopEditing() {
        editing = null;
        titleField.clear();
        amountField.clear();
        datePicker.setValue(defaultDate());
        oneOffButton.setSelected(true);
        formTitle.setText("Add an expense");
        saveButton.setText("Add expense");
        cancelButton.setVisible(false);
        cancelButton.setManaged(false);
        formCard.getStyleClass().remove("editing");
        clearMessage();
        updateHints();
    }

    private void deleteExpense(Expense expense) {
        if (expense == null) return;
        ctx.wallet.deleteExpense(expense);
        if (editing != null && editing.getId().equals(expense.getId())) stopEditing();
        ctx.fireChange();
        ctx.toast("Deleted “" + expense.getTitle() + "”.", AppContext.ToastKind.INFO, "Undo", () -> {
            try {
                ctx.wallet.addExpense(expense);
                ctx.fireChange();
                ctx.toast("Expense restored.", AppContext.ToastKind.OK);
            } catch (RuntimeException ex) {
                ctx.toast("Couldn't restore it: " + ex.getMessage(), AppContext.ToastKind.ERROR);
            }
        });
    }

    // ------------------------------------------------------------ messages & hints

    private void showError(String text, boolean offerAddMoney) {
        message.setText(text);
        message.getStyleClass().removeAll("ok", "error");
        message.getStyleClass().add("error");
        addMoneyLink.setVisible(offerAddMoney);
        addMoneyLink.setManaged(offerAddMoney);
    }

    private void clearMessage() {
        message.setText("");
        addMoneyLink.setVisible(false);
        addMoneyLink.setManaged(false);
    }

    private BigDecimal availableBalance() {
        BigDecimal balance = ctx.wallet.getBalance();
        return editing == null ? balance : balance.add(editing.getAmount());
    }

    private BigDecimal typedAmount() {
        try {
            return Theme.parseMoney(amountField.getText(), "amount", false);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void updateHints() {
        BigDecimal typed = typedAmount();
        BigDecimal available = availableBalance();
        walletHint.getStyleClass().removeAll("hint-bad");
        if (typed != null && typed.compareTo(available) > 0) {
            walletHint.setText("Wallet has " + Theme.money(available) + " — not enough for this.");
            walletHint.getStyleClass().add("hint-bad");
        } else {
            walletHint.setText("Wallet: " + Theme.money(available) + " available");
        }

        budgetHint.getStyleClass().removeAll("hint-bad");
        Category category = categoryBox.getValue();
        LocalDate date = datePicker.getValue();
        if (category == null || date == null || ctx.budget.getCategoryLimit(category).signum() <= 0) {
            budgetHint.setText("");
            return;
        }
        YearMonth month = YearMonth.from(date);
        BigDecimal left = ctx.budget.getRemainingCategoryBudget(category, month, ctx.wallet);
        if (editing != null && editing.getCategory().equals(category)
                && YearMonth.from(editing.getDate()).equals(month)) {
            left = left.add(editing.getAmount());          // the old amount is being replaced
        }
        String base = category.getDisplayName() + ": " + Theme.money(left) + " left in " + Theme.shortMonth(month);
        if (typed != null) {
            BigDecimal after = left.subtract(typed);
            base += "  →  " + Theme.money(after) + " after this";
            if (after.signum() < 0) budgetHint.getStyleClass().add("hint-bad");
        }
        budgetHint.setText(base);
    }

    private LocalDate defaultDate() {
        YearMonth month = ctx.getMonth();
        return month.equals(YearMonth.now()) ? LocalDate.now() : month.atDay(1);
    }

    private static String capitalise(String text) {
        return text.charAt(0) + text.substring(1).toLowerCase();
    }

    // ------------------------------------------------------------ refresh

    public void refresh() {
        loading = true;
        Category chosen = categoryBox.getValue();
        categoryBox.getItems().setAll(ctx.wallet.getCategories());
        categoryBox.setValue(chosen != null && categoryBox.getItems().contains(chosen)
                ? chosen : categoryBox.getItems().get(0));

        Category filter = filterBox.getValue();
        filterBox.getItems().setAll(ALL);
        filterBox.getItems().addAll(ctx.wallet.getCategories());
        filterBox.setValue(filter != null && filterBox.getItems().contains(filter) ? filter : ALL);

        Expense selected = table.getSelectionModel().getSelectedItem();
        master.setAll(ctx.wallet.getExpenses());
        if (selected != null) {
            for (Expense e : table.getItems()) {
                if (e.getId().equals(selected.getId())) { table.getSelectionModel().select(e); break; }
            }
        }
        if (editing == null && titleField.getText().isEmpty() && amountField.getText().isEmpty()) {
            datePicker.setValue(defaultDate());
        }
        loading = false;
        applyFilter();
        updateHints();
    }
}
