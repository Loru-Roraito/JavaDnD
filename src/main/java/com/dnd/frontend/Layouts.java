package com.dnd.frontend;

import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Control;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.stage.Screen;

/**
 * Small helpers that keep layouts stable.
 * Without explicit constraints a GridPane sizes every column and row after its content,
 * so changing a value (a longer class name, a new trait...) makes whole panels jump around.
 */
public final class Layouts {
    private Layouts() {}

    /** Gives the grid fixed column widths, as percentages of the available width. */
    public static void percentColumns(GridPane grid, double... percents) {
        grid.getColumnConstraints().clear();
        for (double percent : percents) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(percent);
            column.setHgrow(Priority.ALWAYS);
            column.setFillWidth(true);
            grid.getColumnConstraints().add(column);
        }
    }

    /**
     * Like {@link #percentColumns}, but every column also has a minimum width, in em (multiples of the font size).
     * The widths depend only on the window size and the font, never on what the columns contain,
     * so panels don't move when their content changes. Columns that would be narrower than their minimum
     * get the minimum, and the others share what is left in proportion to their weights.
     */
    public static void weightedColumns(GridPane grid, double[] weights, double[] minEms) {
        grid.getColumnConstraints().clear();
        grid.setMinWidth(0); // the widths follow the grid, so the grid must not be held wide by the previous widths
        ColumnConstraints[] columns = new ColumnConstraints[weights.length];
        for (int i = 0; i < weights.length; i++) {
            columns[i] = new ColumnConstraints();
            columns[i].setFillWidth(true);
            grid.getColumnConstraints().add(columns[i]);
        }
        Runnable update = () -> {
            double em = baseFontSize();
            double available = grid.getWidth() - grid.snappedLeftInset() - grid.snappedRightInset()
                - grid.getHgap() * (weights.length - 1);
            double[] widths = distribute(Math.max(0, available), weights, minEms, em);
            for (int i = 0; i < columns.length; i++) {
                columns[i].setMinWidth(widths[i]);
                columns[i].setPrefWidth(widths[i]);
                columns[i].setMaxWidth(widths[i]);
            }
        };
        grid.widthProperty().addListener((_, _, _) -> update.run());
        grid.hgapProperty().addListener((_, _, _) -> update.run());
        update.run();
    }

    private static double[] distribute(double available, double[] weights, double[] minEms, double em) {
        int n = weights.length;
        double[] widths = new double[n];
        boolean[] fixed = new boolean[n];
        // Repeatedly pin the columns that fall under their minimum, then share the rest among the others
        for (int pass = 0; pass < n; pass++) {
            double remaining = available;
            double weightSum = 0;
            for (int i = 0; i < n; i++) {
                if (fixed[i]) {
                    remaining -= widths[i];
                } else {
                    weightSum += weights[i];
                }
            }
            boolean changed = false;
            for (int i = 0; i < n; i++) {
                if (fixed[i]) {
                    continue;
                }
                widths[i] = weightSum > 0 ? Math.max(0, remaining) * weights[i] / weightSum : 0;
                if (widths[i] < minEms[i] * em) {
                    widths[i] = minEms[i] * em;
                    fixed[i] = true;
                    changed = true;
                }
            }
            if (!changed) {
                break;
            }
        }
        for (int i = 0; i < n; i++) {
            widths[i] = Math.floor(widths[i]);
        }
        return widths;
    }

    /** Same as {@link #weightedColumns}, for row heights. */
    public static void weightedRows(GridPane grid, double[] weights, double[] minEms) {
        grid.getRowConstraints().clear();
        grid.setMinHeight(0);
        RowConstraints[] rows = new RowConstraints[weights.length];
        for (int i = 0; i < weights.length; i++) {
            rows[i] = new RowConstraints();
            rows[i].setFillHeight(true);
            rows[i].setValignment(VPos.TOP);
            grid.getRowConstraints().add(rows[i]);
        }
        Runnable update = () -> {
            double available = grid.getHeight() - grid.snappedTopInset() - grid.snappedBottomInset()
                - grid.getVgap() * (weights.length - 1);
            double[] heights = distribute(Math.max(0, available), weights, minEms, baseFontSize());
            for (int i = 0; i < rows.length; i++) {
                rows[i].setMinHeight(heights[i]);
                rows[i].setPrefHeight(heights[i]);
                rows[i].setMaxHeight(heights[i]);
            }
        };
        grid.heightProperty().addListener((_, _, _) -> update.run());
        grid.vgapProperty().addListener((_, _, _) -> update.run());
        update.run();
    }

    /**
     * Lets a control or pane stretch over its whole grid cell.
     * Controls (TitledPane, ComboBox...) otherwise stop at their preferred size and float in the middle of the cell.
     */
    public static void fillCell(Region region) {
        region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        region.setMinSize(0, 0); // let the cell shrink: the content scrolls instead of pushing other panels away
        GridPane.setHgrow(region, Priority.ALWAYS);
        GridPane.setVgrow(region, Priority.ALWAYS);
        GridPane.setValignment(region, VPos.TOP);
    }

    /** Lets a form field take the full width of its column, so its width doesn't depend on the selected value. */
    public static void fillWidth(Control control) {
        control.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(control, Priority.ALWAYS);
    }

    /** A row box whose children are vertically centered, so labels sit on the same line as the fields next to them. */
    public static HBox row() {
        HBox box = new HBox(5);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    /** Aligns every child of the grid to the top of its cell. */
    public static void alignTop(GridPane grid) {
        for (Node child : grid.getChildren()) {
            GridPane.setValignment(child, VPos.TOP);
        }
    }

    /**
     * Base font size for the whole UI, picked from the screen size.
     * Every em-based size in the stylesheet (and JavaFX's own control sizes) follows it.
     * The screen bounds are in logical pixels, so OS display scaling is already accounted for.
     */
    public static double baseFontSize() {
        double height = Screen.getPrimary().getVisualBounds().getHeight();
        // ~13px on a 1080p screen, never below 11px or above 16px
        return Math.max(11, Math.min(16, Math.round(height / 80.0)));
    }

    /** Adds the app stylesheet and the screen-based font size to a scene (main window, popups). */
    public static void applyStyle(Scene scene) {
        scene.getStylesheets().add(Layouts.class.getResource("/styles.css").toExternalForm());
        applyFontSize(scene.getRoot());
    }

    /** Same as {@link #applyStyle(Scene)}, for a dialog pane or any other root that isn't a scene. */
    public static void applyStyle(Parent root) {
        root.getStylesheets().add(Layouts.class.getResource("/styles.css").toExternalForm());
        applyFontSize(root);
    }

    private static void applyFontSize(Parent root) {
        root.setStyle("-fx-font-size: " + baseFontSize() + "px;");
    }
}
