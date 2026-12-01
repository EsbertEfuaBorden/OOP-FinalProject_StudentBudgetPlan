package budgetplanner;

import budgetplanner.gui.DashboardView;
import budgetplanner.gui.SummaryView;
import budgetplanner.logic.Budget;
import budgetplanner.logic.MonthlySummary;
import budgetplanner.logic.Wallet;
import budgetplanner.model.Category;
import budgetplanner.model.OneOffExpense;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Main extends Application {
    @Override
    public void start(Stage stage) {
        Wallet wallet = new Wallet(new BigDecimal("1500.00"));
        wallet.addExpense(new OneOffExpense("Lunch", new BigDecimal("45.00"),
                LocalDate.now().withDayOfMonth(2), Category.FOOD));
        wallet.addExpense(new OneOffExpense("Transport", new BigDecimal("25.00"),
                LocalDate.now().withDayOfMonth(3), Category.TRANSPORT));
        wallet.addExpense(new OneOffExpense("Course materials", new BigDecimal("120.00"),
                LocalDate.now().withDayOfMonth(5), Category.BOOKS_AND_SUPPLIES));

        Budget budget = new Budget(new BigDecimal("900.00"));
        budget.setCategoryLimit(Category.FOOD, new BigDecimal("250.00"));
        budget.setCategoryLimit(Category.TRANSPORT, new BigDecimal("150.00"));
        budget.setCategoryLimit(Category.BOOKS_AND_SUPPLIES, new BigDecimal("200.00"));
        budget.setCategoryLimit(Category.ENTERTAINMENT, new BigDecimal("100.00"));

        MonthlySummary summary = new MonthlySummary(wallet, budget);

        Tab dashboardTab = new Tab("Dashboard", new DashboardView(wallet, budget).getView());
        Tab summaryTab = new Tab("Monthly summary", new SummaryView(summary).getView());
        dashboardTab.setClosable(false);
        summaryTab.setClosable(false);

        TabPane tabs = new TabPane(dashboardTab, summaryTab);
        Scene scene = new Scene(tabs, 1000, 680);
        stage.setTitle("Student Budget & Expense Planner");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
