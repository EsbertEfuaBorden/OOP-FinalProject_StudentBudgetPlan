package budgetplanner.gui;

import budgetplanner.model.Alert;
import budgetplanner.model.Category;
import budgetplanner.model.Expense;

import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** The home screen: headline numbers, charts, alerts and the latest expenses. */
public class DashboardView {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private final AppContext ctx;
    private final VBox root = new VBox(18);

    public DashboardView(AppContext ctx) {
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
                buildChartRow(month),
                buildTrendRow(month),
                buildRecent(month));
    }

    // ------------------------------------------------------------ heading

    private Node buildHeading(YearMonth month) {
        int hour = java.time.LocalTime.now().getHour();
        String greeting = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        Label heading = Widgets.label(greeting + "! Here's your money overview.", "headline");

        BigDecimal limit = ctx.budget.getMonthlyLimit();
        BigDecimal spent = ctx.wallet.getMonthlySpending(month);
        String sub;
        if (limit.signum() > 0) {
            double pct = ctx.percentUsed(spent, limit);
            sub = String.format("%s — you have used %.0f%% of your %s budget.",
                    Theme.longMonth(month), pct, Theme.money(limit));
        } else {
            sub = Theme.longMonth(month) + " — set a monthly budget to track your progress.";
        }
        return new VBox(2, heading, Widgets.label(sub, "muted"));
    }

    // ------------------------------------------------------------ KPI cards

    private Node buildKpis(YearMonth month) {
        BigDecimal balance = ctx.wallet.getBalance();
        BigDecimal spent = ctx.wallet.getMonthlySpending(month);
        BigDecimal limit = ctx.budget.getMonthlyLimit();
        BigDecimal previous = ctx.wallet.getMonthlySpending(month.minusMonths(1));

        // spending compared with last month
        String deltaText;
        String deltaStatus = null;
        if (previous.signum() > 0) {
            double change = spent.subtract(previous).doubleValue() / previous.doubleValue() * 100;
            deltaText = (change >= 0 ? "▲ " : "▼ ") + String.format("%.0f%% vs last month", Math.abs(change));
            deltaStatus = change > 0 ? "bad" : "good";
        } else {
            deltaText = "No spending last month";
        }

        // budget remaining
        VBox remainingCard;
        if (limit.signum() > 0) {
            BigDecimal remaining = limit.subtract(spent);
            double pct = ctx.percentUsed(spent, limit);
            remainingCard = Widgets.kpi("◔", "Budget remaining", Theme.money(remaining),
                    String.format("%.0f%% of %s used", pct, Theme.money(limit)),
                    remaining.signum() < 0 ? "bad" : null, Theme.GREEN);
            ProgressBar bar = Widgets.bar(pct);
            remainingCard.getChildren().add(bar);
        } else {
            remainingCard = Widgets.kpi("◔", "Budget remaining", "No limit set", "Set a monthly budget to see this", null, Theme.GREEN);
            remainingCard.getChildren().add(Widgets.link("Set budget →", () -> ctx.navigate(AppContext.Page.BUDGET)));
        }

        // safe daily spend
        YearMonth now = YearMonth.now();
        String dailyValue = "—";
        String dailySub = "Set a budget to see this";
        if (limit.signum() > 0 && !month.isBefore(now)) {
            int daysLeft = month.equals(now) ? month.lengthOfMonth() - LocalDate.now().getDayOfMonth() + 1 : month.lengthOfMonth();
            BigDecimal remaining = limit.subtract(spent);
            if (remaining.signum() > 0) {
                dailyValue = Theme.money(remaining.divide(BigDecimal.valueOf(daysLeft), 2, RoundingMode.HALF_UP));
                dailySub = "per day for the next " + daysLeft + (daysLeft == 1 ? " day" : " days");
            } else {
                dailyValue = Theme.money(BigDecimal.ZERO);
                dailySub = "Budget fully used";
            }
        } else if (limit.signum() > 0) {
            dailySub = "Month is over";
        }

        GridPane grid = Widgets.columns(25, 25, 25, 25);
        VBox balanceCard = Widgets.kpi("₵", "Wallet balance", Theme.money(balance), "Money available to spend", null, Theme.BLUE);
        VBox spentCard = Widgets.kpi("↗", "Spent this month", Theme.money(spent), deltaText, deltaStatus, "#DB2777");
        VBox dailyCard = Widgets.kpi("☀", "Safe to spend daily", dailyValue, dailySub, null, Theme.AMBER);
        grid.add(balanceCard, 0, 0);
        grid.add(spentCard, 1, 0);
        grid.add(remainingCard, 2, 0);
        grid.add(dailyCard, 3, 0);
        for (Node n : grid.getChildren()) Widgets.fill(n);
        return grid;
    }

    // ------------------------------------------------------------ pie + bar

    private Node buildChartRow(YearMonth month) {
        GridPane grid = Widgets.columns(42, 58);
        VBox pie = Widgets.card("Spending by category", null, buildPie(month));
        VBox bars = Widgets.card("Budget vs actual", null, buildBars(month));
        grid.add(pie, 0, 0);
        grid.add(bars, 1, 0);
        Widgets.fill(pie);
        Widgets.fill(bars);
        return grid;
    }

    private Node buildPie(YearMonth month) {
        Map<Category, BigDecimal> spending = ctx.wallet.getSpendingByCategory(month);
        BigDecimal total = ctx.wallet.getMonthlySpending(month);
        if (spending.isEmpty() || total.signum() == 0) {
            return Widgets.emptyState("No spending in " + Theme.longMonth(month),
                    "Add an expense and your breakdown will appear here.",
                    "Add expense", ctx::requestNewExpense);
        }

        PieChart chart = new PieChart();
        chart.setLabelsVisible(false);
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setStartAngle(90);
        chart.setMinHeight(220);
        chart.setPrefHeight(250);

        FlowPane legend = new FlowPane(14, 8);
        legend.setAlignment(Pos.CENTER);

        for (Map.Entry<Category, BigDecimal> entry : spending.entrySet()) {
            if (entry.getValue().signum() <= 0) continue;
            Category category = entry.getKey();
            String color = Theme.colorOf(category);
            double share = entry.getValue().doubleValue() / total.doubleValue() * 100;

            PieChart.Data slice = new PieChart.Data(category.getDisplayName(), entry.getValue().doubleValue());
            chart.getData().add(slice);

            Runnable decorate = () -> {
                Node node = slice.getNode();
                if (node == null) return;
                node.setStyle("-fx-pie-color: " + color + ";");
                node.setCursor(Cursor.HAND);
                Tooltip.install(node, new Tooltip(category.getDisplayName() + "\n"
                        + Theme.money(entry.getValue()) + String.format("  (%.0f%%)", share)
                        + "\nClick to see these expenses"));
                node.setOnMouseEntered(e -> { node.setScaleX(1.04); node.setScaleY(1.04); });
                node.setOnMouseExited(e -> { node.setScaleX(1); node.setScaleY(1); });
                node.setOnMouseClicked(e -> ctx.showExpenses(category));
            };
            if (slice.getNode() != null) decorate.run();
            else slice.nodeProperty().addListener((o, a, b) -> decorate.run());

            HBox item = new HBox(6, Widgets.dot(color, 5),
                    Widgets.label(category.getDisplayName() + "  " + String.format("%.0f%%", share), "legend-text"));
            item.setAlignment(Pos.CENTER_LEFT);
            item.setCursor(Cursor.HAND);
            item.setOnMouseClicked(e -> ctx.showExpenses(category));
            legend.getChildren().add(item);
        }

        Label totalLabel = Widgets.label("Total spent: " + Theme.money(total), "muted");
        VBox box = new VBox(8, chart, legend, totalLabel);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private Node buildBars(YearMonth month) {
        List<Category> shown = new ArrayList<>();
        for (Category category : ctx.allCategories()) {
            if (ctx.budget.getCategoryLimit(category).signum() > 0 || ctx.spentIn(category, month).signum() > 0) {
                shown.add(category);
            }
        }
        if (shown.isEmpty()) {
            return Widgets.emptyState("Nothing to compare yet",
                    "Set category budgets or record expenses to see them side by side.",
                    "Set budgets", () -> ctx.navigate(AppContext.Page.BUDGET));
        }

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setAnimated(false);
        NumberAxis yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(true);
        yAxis.setMinorTickVisible(false);
        yAxis.setAnimated(false);

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setId("budgetChart");
        chart.setAnimated(false);
        chart.setCategoryGap(24);
        chart.setBarGap(3);
        chart.setMinHeight(280);
        chart.setPrefHeight(320);

        XYChart.Series<String, Number> budgetSeries = new XYChart.Series<>();
        budgetSeries.setName("Budget");
        XYChart.Series<String, Number> spentSeries = new XYChart.Series<>();
        spentSeries.setName("Spent");

        for (Category category : shown) {
            BigDecimal limit = ctx.budget.getCategoryLimit(category);
            BigDecimal spent = ctx.spentIn(category, month);
            budgetSeries.getData().add(new XYChart.Data<>(category.getDisplayName(), limit.doubleValue()));
            XYChart.Data<String, Number> spentData = new XYChart.Data<>(category.getDisplayName(), spent.doubleValue());
            spentSeries.getData().add(spentData);

            boolean over = limit.signum() > 0 && spent.compareTo(limit) > 0;
            styleLater(spentData, over ? "-fx-bar-fill: " + Theme.RED + ";" : null,
                    Theme.money(spent) + " spent of " + (limit.signum() > 0 ? Theme.money(limit) : "no limit")
                            + " — " + category.getDisplayName(),
                    () -> ctx.showExpenses(category));
        }
        chart.getData().addAll(budgetSeries, spentSeries);
        return chart;
    }

    // ------------------------------------------------------------ trend + alerts

    private Node buildTrendRow(YearMonth month) {
        GridPane grid = Widgets.columns(60, 40);
        VBox trend = Widgets.card("Spending through the month", null, buildTrend(month));
        VBox alerts = buildAlerts();
        grid.add(trend, 0, 0);
        grid.add(alerts, 1, 0);
        Widgets.fill(trend);
        Widgets.fill(alerts);
        return grid;
    }

    private Node buildTrend(YearMonth month) {
        int days = month.lengthOfMonth();
        YearMonth now = YearMonth.now();
        int lastDay = month.equals(now) ? LocalDate.now().getDayOfMonth() : month.isBefore(now) ? days : 0;

        double[] perDay = new double[days + 1];
        for (Expense expense : ctx.wallet.getExpenses()) {
            if (YearMonth.from(expense.getDate()).equals(month)) {
                perDay[expense.getDate().getDayOfMonth()] += expense.getAmount().doubleValue();
            }
        }
        BigDecimal limit = ctx.budget.getMonthlyLimit();
        boolean anySpending = ctx.wallet.getMonthlySpending(month).signum() > 0;
        if (!anySpending && limit.signum() == 0) {
            return Widgets.emptyState("No data for " + Theme.longMonth(month),
                    "Your running total and budget pace will be drawn here.", null, null);
        }

        NumberAxis xAxis = new NumberAxis(1, days, days > 20 ? 5 : 2);
        xAxis.setMinorTickVisible(false);
        xAxis.setAnimated(false);
        NumberAxis yAxis = new NumberAxis();
        yAxis.setForceZeroInRange(true);
        yAxis.setMinorTickVisible(false);
        yAxis.setAnimated(false);

        AreaChart<Number, Number> chart = new AreaChart<>(xAxis, yAxis);
        chart.setId("trendChart");
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setMinHeight(260);
        chart.setPrefHeight(290);

        XYChart.Series<Number, Number> actual = new XYChart.Series<>();
        actual.setName("Spent so far");
        double running = 0;
        for (int day = 1; day <= lastDay; day++) {
            running += perDay[day];
            actual.getData().add(new XYChart.Data<>(day, running));
        }
        chart.getData().add(actual);

        if (limit.signum() > 0) {
            XYChart.Series<Number, Number> pace = new XYChart.Series<>();
            pace.setName("Budget pace");
            pace.getData().add(new XYChart.Data<>(1, limit.doubleValue() / days));
            pace.getData().add(new XYChart.Data<>(days, limit.doubleValue()));
            chart.getData().add(pace);
        }
        return chart;
    }

    private VBox buildAlerts() {
        List<Alert> alerts = ctx.getAlerts();
        VBox list = new VBox(8);
        for (Alert alert : alerts) list.getChildren().add(Widgets.alertRow(alert));

        long issues = alerts.stream().filter(a -> a.getLevel() != Alert.Level.INFO).count();
        Node badge = issues > 0 ? Widgets.chip(issues + (issues == 1 ? " alert" : " alerts"), Theme.RED) : null;
        VBox card = Widgets.card("Alerts", badge, list,
                Widgets.link("Manage budget →", () -> ctx.navigate(AppContext.Page.BUDGET)));
        return card;
    }

    // ------------------------------------------------------------ recent expenses

    private Node buildRecent(YearMonth month) {
        List<Expense> recent = new ArrayList<>();
        for (Expense expense : ctx.wallet.getExpenses()) {
            if (YearMonth.from(expense.getDate()).equals(month) && recent.size() < 6) recent.add(expense);
        }

        VBox rows = new VBox(2);
        if (recent.isEmpty()) {
            rows.getChildren().add(Widgets.emptyState("No expenses in " + Theme.longMonth(month),
                    "Record your first expense to start tracking.", "Add expense", ctx::requestNewExpense));
        }
        for (Expense expense : recent) {
            String color = Theme.colorOf(expense.getCategory());
            Label title = Widgets.label(expense.getTitle(), "row-title");
            String meta = expense.getCategory().getDisplayName() + "  ·  " + expense.getDate().format(DAY)
                    + (expense.getTypeName().equals("Recurring") ? "  ·  Recurring" : "");
            VBox text = new VBox(1, title, Widgets.label(meta, "muted-small"));
            HBox row = new HBox(12, Widgets.dot(color, 6), text, Widgets.spacer(),
                    Widgets.label("-" + Theme.money(expense.getAmount()), "row-amount"));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-row");
            row.setCursor(Cursor.HAND);
            row.setOnMouseClicked(e -> ctx.showExpenses(null));
            rows.getChildren().add(row);
        }
        return Widgets.card("Latest expenses", Widgets.link("View all →", () -> ctx.showExpenses(null)), rows);
    }

    // ------------------------------------------------------------ helpers

    /** Styles a bar once JavaFX has created its node, adds a tooltip and a click action. */
    private void styleLater(XYChart.Data<String, Number> data, String style, String tip, Runnable onClick) {
        ChangeListener<Node> apply = (o, oldNode, node) -> decorateBar(node, style, tip, onClick);
        if (data.getNode() != null) decorateBar(data.getNode(), style, tip, onClick);
        else data.nodeProperty().addListener(apply);
    }

    private void decorateBar(Node node, String style, String tip, Runnable onClick) {
        if (node == null) return;
        if (style != null) node.setStyle(style);
        Tooltip.install(node, new Tooltip(tip));
        node.setCursor(Cursor.HAND);
        node.setOnMouseClicked(e -> onClick.run());
    }
}
