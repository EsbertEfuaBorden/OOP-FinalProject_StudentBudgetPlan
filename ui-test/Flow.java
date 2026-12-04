import budgetplanner.gui.*;
import budgetplanner.logic.*;
import budgetplanner.model.*;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.animation.PauseTransition;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.io.File;
import java.math.BigDecimal;
import java.util.*;
import javax.imageio.ImageIO;

public class Flow extends Application {
    static final String SHOTS = System.getProperty("java.io.tmpdir") + File.separator + "shots";
    AppContext ctx; Scene scene; AppShell shell;
    void shot(String name) throws Exception {
        WritableImage img = scene.snapshot(null);
        ImageIO.write(SwingFXUtils.fromFXImage(img, null), "png", new File(SHOTS + "/" + name + ".png"));
    }
    void check(String what, boolean ok) { System.out.println((ok ? "PASS  " : "FAIL  ") + what); }
    TextField tf(String prompt) {
        for (Node n : scene.getRoot().lookupAll(".text-field")) if (n instanceof TextField t && prompt.equals(t.getPromptText())) return t;
        throw new RuntimeException("no field " + prompt);
    }
    Button formButton(String text) {
        for (Node n : scene.getRoot().lookupAll(".button")) if (n instanceof Button b && text.equals(b.getText())) {
            Node p = b; boolean inCard = false; while (p != null) { if (p.getStyleClass().contains("card")) inCard = true; p = p.getParent(); }
            if (inCard) return b;
        }
        throw new RuntimeException("no button " + text);
    }
    Label msg() { for (Node n : scene.getRoot().lookupAll(".form-message")) if (n instanceof Label l && l.getStyleClass().contains("error") || n instanceof Label l2 && l2.getStyleClass().contains("form-message") && !l2.getText().isEmpty()) return (Label) n; return null; }
    TableView<Expense> table() { return (TableView<Expense>) scene.getRoot().lookup(".table-view"); }

    @Override public void start(Stage stage) throws Exception {
        new File(SHOTS).mkdirs(); System.out.println("Screenshots go to " + SHOTS);
        Wallet wallet = new Wallet(new BigDecimal("2000.00"));
        Budget budget = new Budget(new BigDecimal("900.00"));
        budgetplanner.Main m = new budgetplanner.Main();
        java.lang.reflect.Method mm = budgetplanner.Main.class.getDeclaredMethod("loadDemoData", Wallet.class, Budget.class);
        mm.setAccessible(true); mm.invoke(m, wallet, budget);
        ctx = new AppContext(wallet, budget);
        shell = new AppShell(ctx);
        scene = new Scene(shell.getRoot(), 1280, 1500);
        scene.getStylesheets().add(Theme.stylesheet());
        shell.installShortcuts(scene);
        stage.setScene(scene); stage.show();
        List<Runnable> steps = new ArrayList<>();
        BigDecimal[] bal = new BigDecimal[1];
        steps.add(() -> { try { shot("A-dashboard-full"); } catch (Exception e) { throw new RuntimeException(e);} ctx.navigate(AppContext.Page.EXPENSES); bal[0] = wallet.getBalance(); });
        steps.add(() -> { // too expensive
            tf("e.g. Lunch at the canteen").setText("Laptop"); tf("0.00").setText("5000");
            formButton("Add expense").fire();
            check("insufficient funds shows message, no crash, wallet unchanged", wallet.getBalance().equals(bal[0]) && msg() != null && msg().getText().contains("Not enough"));
            try { shot("B-insufficient"); } catch (Exception e) {}
        });
        steps.add(() -> { tf("0.00").setText("abc"); formButton("Add expense").fire(); check("bad amount message: " + msg().getText(), msg().getText().contains("must be a number")); });
        steps.add(() -> { tf("0.00").setText("GH₵ 1,2.50".replace("1,2.50","12.50")); tf("e.g. Lunch at the canteen").setText("Coffee"); formButton("Add expense").fire();
            check("valid add: balance -12.50 and table refreshed", wallet.getBalance().equals(bal[0].subtract(new BigDecimal("12.50"))) && table().getItems().stream().anyMatch(e -> e.getTitle().equals("Coffee"))); });
        steps.add(() -> { Expense c = table().getItems().stream().filter(e -> e.getTitle().equals("Coffee")).findFirst().get(); table().getSelectionModel().select(c);
            ((Button) scene.getRoot().lookupAll(".button").stream().filter(n -> n instanceof Button b && "Edit".equals(b.getText())).findFirst().get()).fire(); });
        steps.add(() -> { check("edit mode loaded the form", tf("e.g. Lunch at the canteen").getText().equals("Coffee"));
            tf("0.00").setText("20"); formButton("Save changes").fire();
            check("update adjusts balance (-20 total)", wallet.getBalance().equals(bal[0].subtract(new BigDecimal("20.00")))); try { shot("C-after-edit"); } catch (Exception e) {} });
        steps.add(() -> { Expense c = table().getItems().stream().filter(e -> e.getTitle().equals("Coffee")).findFirst().get(); table().getSelectionModel().select(c);
            ((Button) scene.getRoot().lookupAll(".button").stream().filter(n -> n instanceof Button b && "Delete".equals(b.getText())).findFirst().get()).fire();
            check("delete restores balance", wallet.getBalance().equals(bal[0])); });
        steps.add(() -> { try { shot("D-deleted-toast"); } catch (Exception e) {}
            Hyperlink undo = (Hyperlink) scene.getRoot().lookupAll(".hyperlink").stream().filter(n -> n instanceof Hyperlink h && "Undo".equals(h.getText())).findFirst().get(); undo.fire();
            check("undo brings it back", wallet.getBalance().equals(bal[0].subtract(new BigDecimal("20.00"))) && table().getItems().stream().anyMatch(e -> e.getTitle().equals("Coffee"))); });
        steps.add(() -> { ctx.navigate(AppContext.Page.BUDGET); });
        steps.add(() -> { try { shot("E-budget"); } catch (Exception e) {} ctx.navigate(AppContext.Page.SUMMARY); });
        steps.add(() -> { try { shot("F-summary"); } catch (Exception e) {} 
            // set a category limit from the budget screen and watch the dashboard read it
            ctx.budget.setCategoryLimit(Category.TRANSPORT, new BigDecimal("20.00")); ctx.fireChange(); ctx.navigate(AppContext.Page.DASHBOARD); });
        steps.add(() -> { try { shot("G-dashboard-limit-changed"); } catch (Exception e) {} Platform.exit(); });
        run(steps, 0);
    }
    void run(List<Runnable> steps, int i) {
        PauseTransition p = new PauseTransition(Duration.millis(3000));
        p.setOnFinished(e -> { try { if (i >= steps.size()) { Platform.exit(); return; } steps.get(i).run(); run(steps, i + 1); } catch (Throwable t) { t.printStackTrace(); Platform.exit(); } });
        p.play();
    }
    public static void main(String[] a) { launch(a); }
}
