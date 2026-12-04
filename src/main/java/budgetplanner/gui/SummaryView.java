package budgetplanner.gui;

import budgetplanner.model.Alert;
import budgetplanner.model.Category;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The monthly report for the month chosen in the top bar, with CSV / TXT export. */
public class SummaryView {

    /** One row of the category table. */
    public static final class Row {
        final Category category;
        final BigDecimal spent;
        final BigDecimal limit;
        Row(Category category, BigDecimal spent, BigDecimal limit) {
            this.category = category; this.spent = spent; this.limit = limit;
        }
    }

    private final AppContext ctx;
    private final VBox root = new VBox(18);

    public SummaryView(AppContext ctx) {
        this.ctx = ctx;
        root.setPadding(new Insets(24));
        root.getStyleClass().add("page");
        refresh();
    }

    public Parent getRoot() { return root; }

    public void refresh() {
        YearMonth month = ctx.getMonth();
        root.getChildren().setAll(
                buildHeading(month),
                buildKpis(month),
                buildMiddle(month),
                buildAlerts());
    }

    // ------------------------------------------------------------ heading + export

    private Node buildHeading(YearMonth month) {
        VBox titles = new VBox(2,
                Widgets.label("Summary for " + Theme.longMonth(month), "headline"),
                Widgets.label("Change the month with the arrows at the top.", "muted"));
        Button csv = new Button("Export CSV");
        csv.getStyleClass().add("ghost");
        csv.setOnAction(e -> export(true));
        Button txt = new Button("Export TXT");
        txt.getStyleClass().add("ghost");
        txt.setOnAction(e -> export(false));
        HBox row = new HBox(10, titles, Widgets.spacer(), csv, txt);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void export(boolean csv) {
        YearMonth month = ctx.getMonth();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export monthly summary");
        chooser.setInitialFileName("monthly-summary-" + month + (csv ? ".csv" : ".txt"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                csv ? "CSV files" : "Text files", csv ? "*.csv" : "*.txt"));
        File file = chooser.showSaveDialog(root.getScene().getWindow());
        if (file == null) return;
        try {
            if (csv) ctx.summary.exportCsv(month, file.toPath());
            else ctx.summary.exportTxt(month, file.toPath());
            ctx.toast("Exported " + file.getName() + ".", AppContext.ToastKind.OK);
        } catch (Exception ex) {
            ctx.toast("Export failed: " + ex.getMessage(), AppContext.ToastKind.ERROR);
        }
    }

    // ------------------------------------------------------------ KPIs

    private Node buildKpis(YearMonth month) {
        BigDecimal spent = ctx.summary.getTotalSpending(month);
        BigDecimal limit = ctx.summary.getMonthlyLimit();
        BigDecimal remaining = ctx.summary.getRemainingBudget(month);

        Category top = null;
        BigDecimal topAmount = BigDecimal.ZERO;
        for (Category category : ctx.allCategories()) {
            BigDecimal amount = ctx.spentIn(category, month);
            if (amount.compareTo(topAmount) > 0) { top = category; topAmount = amount; }
        }

        GridPane grid = Widgets.columns(25, 25, 25, 25);
        grid.add(Widgets.kpi("↗", "Total spent", Theme.money(spent),
                ctx.wallet.getExpenses().stream().filter(e -> YearMonth.from(e.getDate()).equals(month)).count() + " expenses",
                null, "#DB2777"), 0, 0);
        grid.add(Widgets.kpi("◎", "Monthly limit", limit.signum() > 0 ? Theme.money(limit) : "Not set",
                limit.signum() > 0 ? String.format("%.0f%% used", ctx.percentUsed(spent, limit)) : "Set it on the Budget screen",
                null, Theme.BLUE), 1, 0);
        grid.add(Widgets.kpi("◔", "Remaining", limit.signum() > 0 ? Theme.money(remaining) : "—",
                limit.signum() > 0 && remaining.signum() < 0 ? "Over budget" : "Left to spend",
                limit.signum() > 0 && remaining.signum() < 0 ? "bad" : null, Theme.GREEN), 2, 0);
        grid.add(Widgets.kpi("★", "Biggest category", top == null ? "—" : top.getDisplayName(),
                top == null ? "No spending yet" : Theme.money(topAmount), null, Theme.AMBER), 3, 0);
        for (Node n : grid.getChildren()) Widgets.fill(n);
        return grid;
    }

    // ------------------------------------------------------------ table + months chart

    private Node buildMiddle(YearMonth month) {
        GridPane grid = Widgets.columns(66, 34);
        VBox table = Widgets.card("By category", null, buildTable(month));
        VBox months = Widgets.card("Last 6 months", null, buildMonthsChart(month));
        grid.add(table, 0, 0);
        grid.add(months, 1, 0);
        Widgets.fill(table);
        Widgets.fill(months);
        return grid;
    }

    private Node buildTable(YearMonth month) {
        List<Row> rows = new ArrayList<>();
        for (Category category : ctx.allCategories()) {
            BigDecimal spent = ctx.spentIn(category, month);
            BigDecimal limit = ctx.budget.getCategoryLimit(category);
            if (spent.signum() > 0 || limit.signum() > 0) rows.add(new Row(category, spent, limit));
        }
        if (rows.isEmpty()) {
            return Widgets.emptyState("Nothing to report for " + Theme.longMonth(month),
                    "Add expenses or set category limits to fill this table.", null, null);
        }
        rows.sort(Comparator.comparing((Row r) -> r.spent).reversed());

        TableView<Row> table = new TableView<>();
        TableColumn<Row, Row> category = new TableColumn<>("Category");
        category.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        category.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Row item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : Widgets.categoryChip(item.category));
            }
        });
        category.setSortable(false);
        category.setPrefWidth(205);

        TableColumn<Row, Row> spent = moneyColumn("Spent", r -> Theme.money(r.spent), false);
        TableColumn<Row, Row> limit = moneyColumn("Limit", r -> r.limit.signum() > 0 ? Theme.money(r.limit) : "—", false);
        TableColumn<Row, Row> left = moneyColumn("Remaining", r -> r.limit.signum() > 0 ? Theme.money(r.limit.subtract(r.spent)) : "—", true);

        TableColumn<Row, Row> used = new TableColumn<>("Used");
        used.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        used.setSortable(false);
        used.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Row item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.limit.signum() <= 0) { setGraphic(null); return; }
                double pct = ctx.percentUsed(item.spent, item.limit);
                ProgressBar bar = Widgets.bar(pct);
                bar.setPrefWidth(100);
                bar.setMaxWidth(Double.MAX_VALUE);
                Label text = Widgets.label(String.format("%.0f%%", pct), "muted-small");
                text.setMinWidth(Label.USE_PREF_SIZE);
                HBox box = new HBox(8, bar, text);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });
        used.setPrefWidth(190);
        spent.setPrefWidth(105);
        limit.setPrefWidth(105);
        left.setPrefWidth(115);

        table.getColumns().add(category);
        table.getColumns().add(spent);
        table.getColumns().add(limit);
        table.getColumns().add(left);
        table.getColumns().add(used);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getItems().setAll(rows);
        table.setFixedCellSize(44);
        table.setPrefHeight(44 * rows.size() + 52);
        table.setMinHeight(150);
        return table;
    }

    private TableColumn<Row, Row> moneyColumn(String title, java.util.function.Function<Row, String> text, boolean colourNegative) {
        TableColumn<Row, Row> column = new TableColumn<>(title);
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        column.setSortable(false);
        column.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Row item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("amount-bad");
                if (empty || item == null) { setText(null); return; }
                setText(text.apply(item));
                setAlignment(Pos.CENTER_RIGHT);
                if (colourNegative && item.limit.signum() > 0 && item.spent.compareTo(item.limit) > 0) {
                    getStyleClass().add("amount-bad");
                }
            }
        });
        return column;
    }

    private Node buildMonthsChart(YearMonth selected) {
        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setAnimated(false);
        NumberAxis yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(true);
        yAxis.setMinorTickVisible(false);
        yAxis.setAnimated(false);

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setId("monthsChart");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setCategoryGap(14);
        chart.setMinHeight(220);
        chart.setPrefHeight(260);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth month = selected.minusMonths(i);
            XYChart.Data<String, Number> data = new XYChart.Data<>(Theme.shortMonth(month),
                    ctx.wallet.getMonthlySpending(month).doubleValue());
            series.getData().add(data);
            boolean isSelected = month.equals(selected);
            Runnable decorate = () -> {
                Node node = data.getNode();
                if (node == null) return;
                node.setStyle("-fx-bar-fill: " + (isSelected ? Theme.BLUE : "#CBD5E1") + ";");
                node.setCursor(Cursor.HAND);
                Tooltip.install(node, new Tooltip(Theme.longMonth(month) + ": "
                        + Theme.money(ctx.wallet.getMonthlySpending(month)) + "\nClick to view this month"));
                node.setOnMouseClicked(e -> ctx.setMonth(month));
            };
            if (data.getNode() != null) decorate.run();
            else data.nodeProperty().addListener((o, a, b) -> decorate.run());
        }
        chart.getData().add(series);
        return chart;
    }

    private Node buildAlerts() {
        VBox list = new VBox(8);
        for (Alert alert : ctx.getAlerts()) list.getChildren().add(Widgets.alertRow(alert));
        return Widgets.card("Alerts", null, list);
    }
}
