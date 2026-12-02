package com.dnd.frontend.tooltip;

import com.dnd.frontend.language.DefinitionManager;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;

public class TooltipTitledPane extends TitledPane {

    private final Label titleLabel; // Label for the title

    // Constructor that accepts the title text and tooltip key
    public TooltipTitledPane(String title, Node content) {
        super(null, content);
        this.titleLabel = new Label(title); // Create a label for the title
        assignTooltip(title); // Assign the tooltip to the title
        this.setGraphic(titleLabel); // Set the label as the title of the TitledPane
        stretchWhenExpanded(this);
    }

    /**
     * Lets the pane fill the space its parent gives it while expanded, and shrink to its title when collapsed.
     * (By default a TitledPane never grows past its preferred size, so it floats in the middle of a grid cell.)
     */
    public static void stretchWhenExpanded(TitledPane pane) {
        pane.setMaxWidth(Double.MAX_VALUE);
        Runnable update = () -> pane.setMaxHeight(pane.isExpanded() ? Double.MAX_VALUE : USE_PREF_SIZE);
        pane.expandedProperty().addListener((_, _, _) -> update.run());
        update.run();
    }

    // Assign a tooltip to the title label
    private void assignTooltip(String tooltipKey) {
        DefinitionManager.assignTooltip(titleLabel, tooltipKey);
    }
}