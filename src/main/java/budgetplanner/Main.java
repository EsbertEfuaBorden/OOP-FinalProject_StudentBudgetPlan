package budgetplanner;

import budgetplanner.gui.AppContext;
import budgetplanner.gui.AppShell;
import budgetplanner.gui.Theme;
import budgetplanner.logic.Budget;
import budgetplanner.logic.Wallet;
import budgetplanner.model.Category;
import budgetplanner.model.OneOffExpense;
import budgetplanner.model.RecurringExpense;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        Wallet wallet = new Wallet(new BigDecimal("2000.00"));
        Budget budget = new Budget(new BigDecimal("900.00"));
        loadDemoData(wallet, budget);

        // One shared context: every screen uses the same wallet, budget and month.
        AppContext context = new AppContext(wallet, budget);
        AppShell shell = new AppShell(context);

        Scene scene = new Scene(shell.getRoot(), 1280, 820);
        scene.getStylesheets().add(Theme.stylesheet());
        shell.installShortcuts(scene);

        stage.setTitle("Student Budget & Expense Planner");
        stage.setScene(scene);
        stage.setMinWidth(980);
        stage.setMinHeight(680);
        stage.show();
    }

    /** Sample data so the charts have something to show. Replace with DataStore load/save later. */
    private void loadDemoData(Wallet wallet, Budget budget) {
        LocalDate today = LocalDate.now();
        LocalDate thisMonth = today.withDayOfMonth(1);
        LocalDate lastMonth = thisMonth.minusMonths(1);
        int d = today.getDayOfMonth();

        // this month (kept on or before today so the trend chart reads naturally)
        wallet.addExpense(new OneOffExpense("Lunch", new BigDecimal("45.00"), thisMonth.withDayOfMonth(Math.min(2, d)), Category.FOOD));
        wallet.addExpense(new OneOffExpense("Transport", new BigDecimal("25.00"), thisMonth.withDayOfMonth(Math.min(3, d)), Category.TRANSPORT));
        wallet.addExpense(new OneOffExpense("Course materials", new BigDecimal("120.00"), thisMonth.withDayOfMonth(Math.min(5, d)), Category.BOOKS_AND_SUPPLIES));
        wallet.addExpense(new OneOffExpense("Groceries", new BigDecimal("85.00"), thisMonth.withDayOfMonth(Math.min(4, d)), Category.FOOD));
        wallet.addExpense(new OneOffExpense("Data bundle", new BigDecimal("30.00"), thisMonth.withDayOfMonth(Math.min(3, d)), Category.AIRTIME_AND_DATA));
        wallet.addExpense(new OneOffExpense("Movie night", new BigDecimal("60.00"), thisMonth.withDayOfMonth(Math.min(4, d)), Category.ENTERTAINMENT));
        wallet.addExpense(new RecurringExpense("Streaming plan", 40.0, Category.ENTERTAINMENT,
                thisMonth.withDayOfMonth(Math.min(1, d)), RecurringExpense.Frequency.MONTHLY));

        // last month, so the "last 6 months" chart and the comparison have history
        wallet.addExpense(new OneOffExpense("Groceries", new BigDecimal("190.00"), lastMonth.withDayOfMonth(8), Category.FOOD));
        wallet.addExpense(new OneOffExpense("Trotro and Bolt", new BigDecimal("95.00"), lastMonth.withDayOfMonth(12), Category.TRANSPORT));
        wallet.addExpense(new OneOffExpense("Hostel utilities", new BigDecimal("160.00"), lastMonth.withDayOfMonth(15), Category.RENT_AND_UTILITIES));
        wallet.addExpense(new OneOffExpense("Textbook", new BigDecimal("140.00"), lastMonth.withDayOfMonth(20), Category.BOOKS_AND_SUPPLIES));

        budget.setCategoryLimit(Category.FOOD, new BigDecimal("250.00"));
        budget.setCategoryLimit(Category.TRANSPORT, new BigDecimal("150.00"));
        budget.setCategoryLimit(Category.BOOKS_AND_SUPPLIES, new BigDecimal("200.00"));
        budget.setCategoryLimit(Category.ENTERTAINMENT, new BigDecimal("100.00"));
        budget.setCategoryLimit(Category.AIRTIME_AND_DATA, new BigDecimal("60.00"));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
