package budgetplanner.gui;

import budgetplanner.model.Alert;
import budgetplanner.model.Category;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

/** Small reusable building blocks so every screen looks and behaves the same. */
final class Widgets {
    private Widgets() {}

    static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }

    static Circle dot(String color, double radius) {
        Circle circle = new Circle(radius);
        circle.setStyle("-fx-fill: " + color + ";");
        return circle;
    }

    static Hyperlink link(String text, Runnable action) {
        Hyperlink link = new Hyperlink(text);
        link.setOnAction(e -> action.run());
        return link;
    }

    /** A white rounded card with a title row (and an optional control on the right). */
    static VBox card(String title, Node right, Node... content) {
        HBox header = new HBox(8, label(title, "card-title"));
        header.setAlignment(Pos.CENTER_LEFT);
        if (right != null) {
            header.getChildren().addAll(spacer(), right);
        }
        VBox card = new VBox(12, header);
        card.getChildren().addAll(content);
        card.getStyleClass().add("card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    /** A grid whose columns share the width by the given percentages. */
    static GridPane columns(double... percents) {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);
        for (double percent : percents) {
            ColumnConstraints constraints = new ColumnConstraints();
            constraints.setPercentWidth(percent);
            constraints.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(constraints);
        }
        return grid;
    }

    static void fill(Node node) {
        GridPane.setHgrow(node, Priority.ALWAYS);
        GridPane.setVgrow(node, Priority.ALWAYS);
        if (node instanceof Region) ((Region) node).setMaxWidth(Double.MAX_VALUE);
        if (node instanceof Region) ((Region) node).setMaxHeight(Double.MAX_VALUE);
    }

    /** A headline number with a small coloured icon badge. */
    static VBox kpi(String glyph, String title, String value, String sub, String subStatus, String accent) {
        Label badge = new Label(glyph);
        badge.setMinSize(34, 34);
        badge.setAlignment(Pos.CENTER);
        badge.setStyle("-fx-background-color: " + accent + "26; -fx-background-radius: 10; "
                + "-fx-text-fill: " + accent + "; -fx-font-size: 16px; -fx-font-weight: bold;");

        HBox top = new HBox(10, label(title, "kpi-title"), spacer(), badge);
        top.setAlignment(Pos.CENTER_LEFT);

        Label valueLabel = label(value, "kpi-value");
        Label subLabel = label(sub, "kpi-sub");
        if (subStatus != null) subLabel.getStyleClass().add("sub-" + subStatus);

        VBox box = new VBox(6, top, valueLabel, subLabel);
        box.getStyleClass().addAll("card", "kpi");
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    static ProgressBar bar(double percent) {
        ProgressBar bar = new ProgressBar(Math.max(0, Math.min(percent / 100.0, 1.0)));
        bar.getStyleClass().add(Theme.statusOf(percent));
        bar.setMaxWidth(Double.MAX_VALUE);
        return bar;
    }

    /** A small coloured pill, e.g. the category name in a table. */
    static Label chip(String text, String color) {
        Label chip = new Label(text);
        chip.setMinWidth(Label.USE_PREF_SIZE);
        chip.setStyle("-fx-background-color: " + color + "22; -fx-text-fill: " + color
                + "; -fx-background-radius: 20; -fx-padding: 3 10; -fx-font-weight: bold; -fx-font-size: 11px;");
        return chip;
    }

    static Node categoryChip(Category category) {
        return chip(category.getDisplayName(), Theme.colorOf(category));
    }

    static Node alertRow(Alert alert) {
        String[] colors = Theme.alertColors(alert.getLevel());
        Label title = label(alert.getTitle(), "alert-title");
        title.setStyle("-fx-text-fill: " + colors[1] + ";");
        Label message = label(alert.getMessage(), "alert-message");
        message.setWrapText(true);
        message.setStyle("-fx-text-fill: " + colors[1] + ";");
        VBox box = new VBox(2, title, message);
        box.setPadding(new Insets(10, 14, 10, 14));
        box.setStyle("-fx-background-color: " + colors[0] + "; -fx-background-radius: 10;");
        return box;
    }

    static Node emptyState(String title, String message, String buttonText, Runnable action) {
        VBox box = new VBox(6, label(title, "empty-title"), label(message, "empty-message"));
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(24, 12, 24, 12));
        if (buttonText != null) {
            Button button = new Button(buttonText);
            button.getStyleClass().add("primary");
            button.setOnAction(e -> action.run());
            VBox.setMargin(button, new Insets(8, 0, 0, 0));
            box.getChildren().add(button);
        }
        return box;
    }
}
