package com.dnd.frontend.tooltip;

import com.dnd.frontend.language.TranslationManager;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;

/** A TitledPane whose title has the tooltip of a glossary entry. */
public class TooltipTitledPane extends TitledPane {

    /** Title is the translation of the ID, with its tooltip. */
    public TooltipTitledPane(String id, Node content) {
        this(TranslationManager.getTranslation(id), id, content);
    }

    /** Title is the given text, with the tooltip of the ID. */
    public TooltipTitledPane(String title, String id, Node content) {
        super(null, content);
        Label titleLabel = new Label(title);
        Tooltips.install(titleLabel, id);
        setGraphic(titleLabel);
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
}
