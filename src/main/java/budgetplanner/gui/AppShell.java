package budgetplanner.gui;

import budgetplanner.gui.AppContext.Page;
import budgetplanner.gui.AppContext.ToastKind;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.Map;

/**
 * The frame around every screen: a side panel for navigation, a top bar with the
 * month switcher and quick actions, and a place for pop-up messages (toasts).
 */
public class AppShell {

    private final AppContext ctx;
    private final BorderPane root = new BorderPane();
    private final StackPane pageHolder = new StackPane();
    private final StackPane overlay = new StackPane();
    private final VBox toastBox = new VBox();

    private final Map<Page, ScrollPane> pages = new EnumMap<>(Page.class);
    private final Map<Page, ToggleButton> navButtons = new EnumMap<>(Page.class);
    private final Label pageTitle = new Label();
    private final Label monthLabel = new Label();
    private final Label balanceLabel = new Label();
    private PauseTransition toastTimer;

    private final DashboardView dashboard;
    private final ExpensesView expenses;
    private final BudgetView budgetView;
    private final SummaryView summaryView;

    public AppShell(AppContext ctx) {
        this.ctx = ctx;
        dashboard = new DashboardView(ctx);
        expenses = new ExpensesView(ctx);
        budgetView = new BudgetView(ctx);
        summaryView = new SummaryView(ctx);

        pages.put(Page.DASHBOARD, wrap(dashboard.getRoot(), false));
        pages.put(Page.EXPENSES, wrap(expenses.getRoot(), true));
        pages.put(Page.BUDGET, wrap(budgetView.getRoot(), false));
        pages.put(Page.SUMMARY, wrap(summaryView.getRoot(), false));
        pageHolder.getChildren().addAll(pages.values());

        toastBox.setAlignment(Pos.BOTTOM_CENTER);
        toastBox.setPickOnBounds(false);
        toastBox.setPadding(new Insets(0, 0, 24, 0));
        overlay.getChildren().addAll(pageHolder, toastBox);

        root.getStyleClass().add("app-root");
        root.setLeft(buildSidebar());
        root.setTop(buildTopBar());
        root.setCenter(overlay);

        // every screen refreshes whenever anything changes
        ctx.onChange(this::refreshAll);
        ctx.setNavigator(this::show);
        ctx.setToaster(this::showToast);
        ctx.setAddMoneyHandler(this::showAddMoneyDialog);

        show(Page.DASHBOARD);
        refreshChrome();
    }

    public Parent getRoot() { return root; }

    public void installShortcuts(Scene scene) {
        Page[] all = Page.values();
        KeyCode[] keys = {KeyCode.DIGIT1, KeyCode.DIGIT2, KeyCode.DIGIT3, KeyCode.DIGIT4};
        for (int i = 0; i < all.length; i++) {
            Page page = all[i];
            scene.getAccelerators().put(new KeyCodeCombination(keys[i], KeyCombination.SHORTCUT_DOWN), () -> show(page));
        }
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN), ctx::requestNewExpense);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.LEFT, KeyCombination.SHORTCUT_DOWN), () -> ctx.shiftMonth(-1));
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.RIGHT, KeyCombination.SHORTCUT_DOWN), () -> ctx.shiftMonth(1));
    }

    // ------------------------------------------------------------ building

    private ScrollPane wrap(Parent content, boolean fitHeight) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(fitHeight);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }

    private Node buildSidebar() {
        Label brand = Widgets.label("Student Budget", "brand-title");
        Label sub = Widgets.label("Expense planner", "brand-sub");
        VBox brandBox = new VBox(2, brand, sub);
        brandBox.setPadding(new Insets(0, 0, 18, 6));

        ToggleGroup group = new ToggleGroup();
        VBox nav = new VBox(4);
        int index = 1;
        for (Page page : Page.values()) {
            ToggleButton button = new ToggleButton(page.glyph + "   " + page.title);
            button.setToggleGroup(group);
            button.setMaxWidth(Double.MAX_VALUE);
            button.getStyleClass().add("nav-button");
            button.setOnAction(e -> show(page));
            Label hint = Widgets.label("", "nav-hint");
            navButtons.put(page, button);
            nav.getChildren().add(button);
            index++;
        }
        group.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null && a != null) a.setSelected(true);   // never leave nothing selected
        });

        balanceLabel.getStyleClass().add("wallet-amount");
        Button addMoney = new Button("＋  Add money");
        addMoney.getStyleClass().add("wallet-button");
        addMoney.setMaxWidth(Double.MAX_VALUE);
        addMoney.setOnAction(e -> showAddMoneyDialog());
        VBox wallet = new VBox(6, Widgets.label("WALLET BALANCE", "wallet-label"), balanceLabel, addMoney);
        wallet.getStyleClass().add("wallet-card");

        Label shortcuts = Widgets.label("Ctrl/⌘ + 1–4 switch screens\nCtrl/⌘ + N new expense", "nav-hint");

        VBox sidebar = new VBox(0, brandBox, nav, Widgets.spacer(), wallet, shortcuts);
        VBox.setVgrow(sidebar.getChildren().get(2), Priority.ALWAYS);
        VBox.setMargin(shortcuts, new Insets(12, 0, 0, 6));
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(230);
        sidebar.setMinWidth(230);
        return sidebar;
    }

    private Node buildTopBar() {
        pageTitle.getStyleClass().add("page-title");

        Button previous = new Button("‹");
        previous.getStyleClass().add("month-arrow");
        previous.setOnAction(e -> ctx.shiftMonth(-1));
        Button next = new Button("›");
        next.getStyleClass().add("month-arrow");
        next.setOnAction(e -> ctx.shiftMonth(1));
        monthLabel.getStyleClass().add("month-label");
        monthLabel.setMinWidth(130);
        monthLabel.setAlignment(Pos.CENTER);
        Button today = new Button("Today");
        today.getStyleClass().add("ghost");
        today.setOnAction(e -> ctx.setMonth(YearMonth.now()));
        HBox monthSwitcher = new HBox(4, previous, monthLabel, next, today);
        monthSwitcher.setAlignment(Pos.CENTER_LEFT);

        Button add = new Button("＋  Add expense");
        add.getStyleClass().add("primary");
        add.setOnAction(e -> ctx.requestNewExpense());

        HBox bar = new HBox(18, pageTitle, Widgets.spacer(), monthSwitcher, add);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("topbar");
        return bar;
    }

    // ------------------------------------------------------------ behaviour

    private void show(Page page) {
        for (Map.Entry<Page, ScrollPane> entry : pages.entrySet()) {
            boolean visible = entry.getKey() == page;
            entry.getValue().setVisible(visible);
            entry.getValue().setManaged(visible);
        }
        navButtons.get(page).setSelected(true);
        pageTitle.setText(page.title);
    }

    private void refreshAll() {
        dashboard.refresh();
        expenses.refresh();
        budgetView.refresh();
        summaryView.refresh();
        refreshChrome();
    }

    private void refreshChrome() {
        monthLabel.setText(Theme.longMonth(ctx.getMonth()));
        balanceLabel.setText(Theme.money(ctx.wallet.getBalance()));
    }

    // ------------------------------------------------------------ add money dialog

    private void showAddMoneyDialog() {
        Dialog<BigDecimal> dialog = new Dialog<>();
        dialog.setTitle("Add money");
        dialog.setHeaderText("Top up your wallet");
        if (root.getScene() != null) dialog.initOwner(root.getScene().getWindow());
        dialog.getDialogPane().getStylesheets().add(Theme.stylesheet());
        dialog.getDialogPane().getStyleClass().add("dialog");

        ButtonType addType = new ButtonType("Add money", ButtonBar_OK());
        dialog.getDialogPane().getButtonTypes().addAll(addType, ButtonType.CANCEL);

        TextField amount = new TextField();
        amount.setPromptText("e.g. 500");
        Label error = Widgets.label("", "form-message");
        error.getStyleClass().add("error");
        VBox content = new VBox(8,
                Widgets.label("Current balance: " + Theme.money(ctx.wallet.getBalance()), "muted"),
                Widgets.label("Amount (" + Theme.CURRENCY + ")", "field-label"), amount, error);
        content.setPadding(new Insets(10, 6, 0, 6));
        content.setPrefWidth(320);
        dialog.getDialogPane().setContent(content);

        Node ok = dialog.getDialogPane().lookupButton(addType);
        ok.getStyleClass().add("primary");
        ok.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                Theme.parseMoney(amount.getText(), "amount", false);
            } catch (IllegalArgumentException e) {
                error.setText(e.getMessage());
                event.consume();                       // keep the dialog open so they can fix it
            }
        });
        dialog.setResultConverter(type -> type == addType
                ? Theme.parseMoney(amount.getText(), "amount", false) : null);
        dialog.setOnShown(e -> amount.requestFocus());

        dialog.showAndWait().ifPresent(value -> {
            ctx.wallet.addMoney(value);
            ctx.fireChange();
            ctx.toast(Theme.money(value) + " added to your wallet.", ToastKind.OK);
        });
    }

    private static javafx.scene.control.ButtonBar.ButtonData ButtonBar_OK() {
        return javafx.scene.control.ButtonBar.ButtonData.OK_DONE;
    }

    // ------------------------------------------------------------ toasts

    private void showToast(String message, ToastKind kind, String actionLabel, Runnable action) {
        if (toastTimer != null) toastTimer.stop();
        toastBox.getChildren().clear();

        Label text = new Label(message);
        text.getStyleClass().add("toast-text");
        HBox toast = new HBox(14, text);
        toast.setAlignment(Pos.CENTER_LEFT);
        toast.getStyleClass().addAll("toast", kind.name().toLowerCase());
        toast.setMaxWidth(560);
        toast.setMaxHeight(HBox.USE_PREF_SIZE);

        if (actionLabel != null && action != null) {
            Hyperlink link = new Hyperlink(actionLabel);
            link.setOnAction(e -> {
                toastBox.getChildren().clear();
                action.run();
            });
            toast.getChildren().add(link);
        }
        toastBox.getChildren().add(toast);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(160), toast);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();

        toastTimer = new PauseTransition(Duration.seconds(action != null ? 7 : 3.5));
        toastTimer.setOnFinished(e -> {
            FadeTransition out = new FadeTransition(Duration.millis(250), toast);
            out.setToValue(0);
            out.setOnFinished(ev -> toastBox.getChildren().remove(toast));
            out.play();
        });
        toastTimer.play();
    }
}
