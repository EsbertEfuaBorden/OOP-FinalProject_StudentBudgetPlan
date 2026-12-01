package budgetplanner.gui;

import budgetplanner.logic.MonthlySummary;
import budgetplanner.model.Category;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;

public class SummaryView {
    private final MonthlySummary summary;
    private final VBox root = new VBox(14);
    private final ComboBox<YearMonth> monthPicker = new ComboBox<>();
    private final Label totalLabel = new Label();
    private final Label remainingLabel = new Label();
    private final TableView<CategoryRow> table = new TableView<>();

    public SummaryView(MonthlySummary summary) {
        this.summary = summary;
        build();
        refresh();
    }

    public Parent getView() { return root; }

    private void build() {
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #f5f7fb;");
        Label heading = new Label("Monthly spending summary");
        heading.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        YearMonth current = YearMonth.now();
        for (int i = 0; i < 12; i++) monthPicker.getItems().add(current.minusMonths(i));
        monthPicker.setValue(current);
        monthPicker.setOnAction(event -> refresh());

        Button csvButton = new Button("Export CSV");
        csvButton.setOnAction(event -> export(true));
        Button txtButton = new Button("Export TXT");
        txtButton.setOnAction(event -> export(false));

        HBox controls = new HBox(10, new Label("Select month:"), monthPicker, csvButton, txtButton);
        totalLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        remainingLabel.setStyle("-fx-font-size: 15px;");

        TableColumn<CategoryRow, String> categoryCol = new TableColumn<>("Category");
        categoryCol.setCellValueFactory(new PropertyValueFactory<>("category"));
        TableColumn<CategoryRow, String> spentCol = new TableColumn<>("Spent");
        spentCol.setCellValueFactory(new PropertyValueFactory<>("spent"));
        TableColumn<CategoryRow, String> limitCol = new TableColumn<>("Budget limit");
        limitCol.setCellValueFactory(new PropertyValueFactory<>("limit"));
        TableColumn<CategoryRow, String> remainingCol = new TableColumn<>("Remaining");
        remainingCol.setCellValueFactory(new PropertyValueFactory<>("remaining"));
        table.getColumns().addAll(categoryCol, spentCol, limitCol, remainingCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPrefHeight(360);

        root.getChildren().addAll(heading, controls, totalLabel, remainingLabel, table);
    }

    private void refresh() {
        YearMonth month = monthPicker.getValue();
        if (month == null) return;
        totalLabel.setText("Total spending: " + money(summary.getTotalSpending(month)));
        remainingLabel.setText("Monthly budget remaining: " + money(summary.getRemainingBudget(month)));
        table.getItems().clear();

        Map<Category, BigDecimal> totals = summary.getCategoryTotals(month);
        Map<Category, BigDecimal> remaining = summary.getCategoryRemaining(month);
        for (Category category : Category.values()) {
            BigDecimal spent = totals.getOrDefault(category, BigDecimal.ZERO);
            BigDecimal limit = summary.getCategoryRemaining(month).containsKey(category)
                    ? spent.add(remaining.get(category)) : BigDecimal.ZERO;
            if (spent.compareTo(BigDecimal.ZERO) > 0 || limit.compareTo(BigDecimal.ZERO) > 0) {
                table.getItems().add(new CategoryRow(category.getDisplayName(), money(spent),
                        money(limit), money(limit.subtract(spent))));
            }
        }
    }

    private void export(boolean csv) {
        YearMonth month = monthPicker.getValue();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export monthly summary");
        chooser.setInitialFileName("monthly-summary-" + month + (csv ? ".csv" : ".txt"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                csv ? "CSV files" : "Text files", csv ? "*.csv" : "*.txt"));
        File file = chooser.showSaveDialog(root.getScene().getWindow());
        if (file == null) return;
        try {
            if (csv) summary.exportCsv(month, file.toPath());
            else summary.exportTxt(month, file.toPath());
            totalLabel.setText("Exported successfully: " + file.getName());
        } catch (Exception ex) {
            totalLabel.setText("Export failed: " + ex.getMessage());
        }
    }

    private static String money(BigDecimal value) {
        return "GH₵" + value.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public static class CategoryRow {
        private final String category, spent, limit, remaining;
        public CategoryRow(String category, String spent, String limit, String remaining) {
            this.category = category; this.spent = spent; this.limit = limit; this.remaining = remaining;
        }
        public String getCategory() { return category; }
        public String getSpent() { return spent; }
        public String getLimit() { return limit; }
        public String getRemaining() { return remaining; }
    }
}
