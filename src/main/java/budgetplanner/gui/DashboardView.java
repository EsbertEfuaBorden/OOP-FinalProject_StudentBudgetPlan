package budgetplanner.gui;

import budgetplanner.logic.Budget;
import budgetplanner.logic.Wallet;
import budgetplanner.model.Alert;
import budgetplanner.model.Expense;
import budgetplanner.logic.MonthlySummary;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.YearMonth;

public class DashboardView {
    private final Wallet wallet;
    private final Budget budget;
    private final VBox root = new VBox(18);

    public DashboardView(Wallet wallet, Budget budget) {
        this.wallet = wallet;
        this.budget = budget;
        build();
    }

    public Parent getView() { return root; }

    public void refresh() {
        root.getChildren().clear();
        build();
    }

    private void build() {
        YearMonth month = YearMonth.now();
        MonthlySummary summary = new MonthlySummary(wallet, budget);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #f5f7fb;");

        Label heading = new Label("Good day! Here's your money overview.");
        heading.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        GridPane cards = new GridPane();
        cards.setHgap(14);
        cards.setVgap(14);
        cards.add(metricCard("Wallet balance", money(wallet.getBalance())), 0, 0);
        cards.add(metricCard("Spent this month", money(wallet.getMonthlySpending(month))), 1, 0);
        cards.add(metricCard("Budget remaining", money(budget.getRemainingBudget(month, wallet))), 2, 0);

        Label recentTitle = new Label("Recent expenses");
        recentTitle.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
        ListView<String> recent = new ListView<>();
        for (Expense expense : wallet.getRecentExpenses(5)) {
            recent.getItems().add(expense.getDate() + "  •  " + expense.getDescription()
                    + "  •  " + expense.getCategory().getDisplayName() + "  •  " + money(expense.getAmount()));
        }
        if (recent.getItems().isEmpty()) recent.getItems().add("No expenses recorded yet.");

        Label alertsTitle = new Label("Alerts");
        alertsTitle.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
        ListView<String> alerts = new ListView<>();
        for (Alert alert : summary.getAlerts(month))
            alerts.getItems().add(alert.getLevel() + " — " + alert.getTitle() + ": " + alert.getMessage());

        root.getChildren().addAll(heading, cards, recentTitle, recent, alertsTitle, alerts);
    }

    private VBox metricCard(String title, String value) {
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: #64748b; -fx-font-size: 13px;");
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 21px; -fx-font-weight: bold; -fx-text-fill: #173b67;");
        VBox card = new VBox(8, titleLabel, valueLabel);
        card.setPadding(new Insets(18));
        card.setMinWidth(220);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12;");
        return card;
    }

    private static String money(BigDecimal value) {
        return "GH₵" + value.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
