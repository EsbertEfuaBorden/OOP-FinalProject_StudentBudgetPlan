package budgetplanner;

import budgetplanner.gui.DashboardView;
import budgetplanner.gui.SummaryView;
import budgetplanner.gui.BudgetView;
import budgetplanner.gui.ExpensesView;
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

        // Dashboard
        DashboardView dashboardView = new DashboardView(wallet, budget);
        Tab dashboardTab = new Tab("Dashboard", dashboardView.getView());

        // Summary tab
        Tab summaryTab = new Tab("Monthly Summary");

        // Refresh dashboard and summary whenever expenses or budgets change
        Runnable refreshAll = () -> {
            dashboardView.refresh();
            summaryTab.setContent(new SummaryView(summary).getView());
        };

        // Expenses
        ExpensesView expensesView = new ExpensesView(wallet, refreshAll);
        Tab expensesTab = new Tab("Expenses", expensesView.getRoot());

        // Budget
        BudgetView budgetView = new BudgetView(wallet, budget, refreshAll);
        Tab budgetTab = new Tab("Budget", budgetView.getRoot());

        // Initial summary content
        summaryTab.setContent(new SummaryView(summary).getView());

        dashboardTab.setClosable(false);
        expensesTab.setClosable(false);
        budgetTab.setClosable(false);
        summaryTab.setClosable(false);

        TabPane tabs = new TabPane(
                dashboardTab,
                expensesTab,
                budgetTab,
                summaryTab
        );

        Scene scene = new Scene(tabs, 1100, 750);

        stage.setTitle("Student Budget & Expense Planner");
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(650);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
