package budgetplanner.gui;

import budgetplanner.model.Category;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Set the overall monthly limit and a limit for every category, right on its own card.
 * Progress is always for the month chosen in the top bar.
 */
public class BudgetView {

    private final AppContext ctx;
    private final VBox root = new VBox(18);

    public BudgetView(AppContext ctx) {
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
                buildTotalCard(month),
                buildAllocationCard(),
                buildCategoryCards(month));
    }

    private Node buildHeading(YearMonth month) {
        return new VBox(2,
                Widgets.label("Your budget", "headline"),
                Widgets.label("Progress shown for " + Theme.longMonth(month)
                        + ". Limits apply to every month.", "muted"));
    }

    // ------------------------------------------------------------ total limit

    private Node buildTotalCard(YearMonth month) {
        BigDecimal limit = ctx.budget.getMonthlyLimit();
        BigDecimal spent = ctx.wallet.getMonthlySpending(month);
        double pct = ctx.percentUsed(spent, limit);

        VBox left = new VBox(8);
        if (limit.signum() > 0) {
            String status = Theme.statusOf(pct);
            Label big = Widgets.label(Theme.money(spent) + " of " + Theme.money(limit), "big-number");
            ProgressBar bar = Widgets.bar(pct);
            bar.setPrefHeight(16);
            BigDecimal remaining = limit.subtract(spent);
            String text = remaining.signum() >= 0
                    ? Theme.money(remaining) + " left (" + String.format("%.0f%%", pct) + " used)"
                    : "Over budget by " + Theme.money(remaining.negate());
            Label note = Widgets.label(text, "status-" + status);
            left.getChildren().addAll(big, bar, note);
        } else {
            left.getChildren().addAll(
                    Widgets.label("No monthly limit yet", "big-number"),
                    Widgets.label("Set one on the right to track how much of your money you've used.", "muted"));
        }

        TextField field = new TextField(limit.signum() > 0 ? limit.toPlainString() : "");
        field.setPromptText("e.g. 900");
        Button set = new Button("Set limit");
        set.getStyleClass().add("primary");
        set.setMinWidth(Button.USE_PREF_SIZE);
        Runnable apply = () -> setTotalLimit(field.getText());
        set.setOnAction(e -> apply.run());
        field.setOnAction(e -> apply.run());
        HBox form = new HBox(8, field, set);
        HBox.setHgrow(field, Priority.ALWAYS);
        VBox right = new VBox(6, Widgets.label("Monthly limit (" + Theme.CURRENCY + ")", "field-label"), form);
        if (limit.signum() > 0) {
            right.getChildren().add(Widgets.link("Remove limit", () -> setTotalLimit("0")));
        }
        right.setMinWidth(300);
        right.setPrefWidth(320);

        HBox row = new HBox(32, left, right);
        HBox.setHgrow(left, Priority.ALWAYS);
        left.setMaxWidth(Double.MAX_VALUE);
        row.setAlignment(Pos.CENTER_LEFT);
        return Widgets.card("Overall monthly budget", null, row);
    }

    private void setTotalLimit(String text) {
        try {
            BigDecimal value = Theme.parseMoney(text, "monthly limit", true);
            ctx.budget.setMonthlyLimit(value);
            ctx.fireChange();
            ctx.toast(value.signum() == 0 ? "Monthly limit removed."
                    : "Monthly limit set to " + Theme.money(value) + ".", AppContext.ToastKind.OK);
        } catch (IllegalArgumentException e) {
            ctx.toast(e.getMessage(), AppContext.ToastKind.ERROR);
        }
    }

    // ------------------------------------------------------------ allocation bar

    private Node buildAllocationCard() {
        BigDecimal total = ctx.budget.getMonthlyLimit();
        BigDecimal allocated = BigDecimal.ZERO;
        for (Category category : ctx.allCategories()) allocated = allocated.add(ctx.budget.getCategoryLimit(category));

        if (allocated.signum() == 0) {
            return Widgets.card("How your budget is split", null,
                    Widgets.label("Give categories a limit below and you'll see how they add up against your monthly budget.", "muted"));
        }

        BigDecimal scale = total.max(allocated);
        HBox bar = new HBox(2);
        bar.setMinHeight(18);
        bar.setPrefHeight(18);
        bar.setMaxHeight(18);
        for (Category category : ctx.allCategories()) {
            BigDecimal limit = ctx.budget.getCategoryLimit(category);
            if (limit.signum() <= 0) continue;
            bar.getChildren().add(segment(Theme.colorOf(category), limit.doubleValue() / scale.doubleValue(), bar,
                    category.getDisplayName() + ": " + Theme.money(limit)));
        }
        if (total.compareTo(allocated) > 0) {
            bar.getChildren().add(segment("#E2E8F0", total.subtract(allocated).doubleValue() / scale.doubleValue(), bar,
                    "Unallocated: " + Theme.money(total.subtract(allocated))));
        }

        String caption;
        String style = "muted";
        if (total.signum() == 0) {
            caption = "Category limits add up to " + Theme.money(allocated) + ". Set a monthly limit to compare.";
        } else if (allocated.compareTo(total) > 0) {
            caption = "Your category limits add up to " + Theme.money(allocated) + ", which is "
                    + Theme.money(allocated.subtract(total)) + " more than your monthly limit of " + Theme.money(total) + ".";
            style = "status-over";
        } else {
            caption = Theme.money(allocated) + " of " + Theme.money(total) + " is assigned to categories ("
                    + Theme.money(total.subtract(allocated)) + " unassigned).";
        }
        return Widgets.card("How your budget is split", null, bar, Widgets.label(caption, style));
    }

    private Region segment(String color, double fraction, HBox parent, String tip) {
        Region region = new Region();
        region.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 4;");
        region.prefWidthProperty().bind(parent.widthProperty().multiply(Math.max(fraction, 0.0)));
        region.setMinWidth(0);
        javafx.scene.control.Tooltip.install(region, new javafx.scene.control.Tooltip(tip));
        return region;
    }

    // ------------------------------------------------------------ category cards

    private Node buildCategoryCards(YearMonth month) {
        FlowPane flow = new FlowPane(16, 16);
        flow.prefWrapLengthProperty().bind(root.widthProperty().subtract(48));
        for (Category category : ctx.allCategories()) {
            flow.getChildren().add(categoryCard(category, month));
        }
        return new VBox(10, Widgets.label("Category limits", "section-title"), flow);
    }

    private VBox categoryCard(Category category, YearMonth month) {
        BigDecimal limit = ctx.budget.getCategoryLimit(category);
        BigDecimal spent = ctx.spentIn(category, month);
        double pct = ctx.percentUsed(spent, limit);
        String color = Theme.colorOf(category);

        HBox header = new HBox(8, Widgets.dot(color, 6), Widgets.label(category.getDisplayName(), "card-title"), Widgets.spacer());
        header.setAlignment(Pos.CENTER_LEFT);

        VBox body = new VBox(8, header);
        if (limit.signum() > 0) {
            String status = Theme.statusOf(pct);
            header.getChildren().add(Widgets.chip(status.equals("over") ? "Over" : status.equals("warn") ? (pct >= 100 ? "Limit reached" : "Almost") : "On track",
                    Theme.statusColor(status)));
            BigDecimal remaining = limit.subtract(spent);
            body.getChildren().addAll(
                    Widgets.label(Theme.money(spent) + " of " + Theme.money(limit), "row-title"),
                    Widgets.bar(pct),
                    Widgets.label(remaining.signum() >= 0 ? Theme.money(remaining) + " left"
                            : "Over by " + Theme.money(remaining.negate()), "status-" + status));
        } else {
            body.getChildren().addAll(
                    Widgets.label(spent.signum() > 0 ? Theme.money(spent) + " spent, no limit" : "No limit set", "muted"),
                    Widgets.bar(0));
        }

        TextField field = new TextField(limit.signum() > 0 ? limit.toPlainString() : "");
        field.setPromptText("Limit");
        Button set = new Button("Set");
        set.getStyleClass().add("ghost");
        set.setMinWidth(Button.USE_PREF_SIZE);
        Runnable apply = () -> setCategoryLimit(category, field.getText());
        set.setOnAction(e -> apply.run());
        field.setOnAction(e -> apply.run());
        HBox edit = new HBox(8, field, set);
        HBox.setHgrow(field, Priority.ALWAYS);
        body.getChildren().add(edit);
        if (limit.signum() > 0) {
            body.getChildren().add(Widgets.link("Remove limit", () -> setCategoryLimit(category, "0")));
        }

        VBox card = new VBox(body);
        card.getStyleClass().add("card");
        // 3 cards per row on wide windows, 2 on narrower ones, always filling the row
        card.prefWidthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(() -> {
            double available = root.getWidth() - 48;
            int columns = available >= 900 ? 3 : 2;
            return Math.max(230, Math.floor((available - 16 * (columns - 1)) / columns) - 1);
        }, root.widthProperty()));
        card.setMinWidth(230);
        return card;
    }

    private void setCategoryLimit(Category category, String text) {
        try {
            BigDecimal value = Theme.parseMoney(text, "limit", true);
            ctx.budget.setCategoryLimit(category, value);
            ctx.fireChange();
            ctx.toast(value.signum() == 0 ? category.getDisplayName() + " limit removed."
                    : category.getDisplayName() + " limit set to " + Theme.money(value) + ".", AppContext.ToastKind.OK);
        } catch (IllegalArgumentException e) {
            ctx.toast(e.getMessage(), AppContext.ToastKind.ERROR);
        }
    }
}
