package com.dnd.frontend.tooltip;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

/** Opens definitions in tabs of the main TabPane, one tab per definition. */
public final class DefinitionTabs {
    public static final String TITLE_STYLE_CLASS = "glossary-title";
    private static final String KEY = DefinitionTabs.class.getName() + ".key";

    private static TabPane tabPane;

    private DefinitionTabs() {}

    /** Called once at startup with the window's main TabPane. */
    public static void setTabPane(TabPane mainTabPane) {
        tabPane = mainTabPane;
    }

    /** Opens the definition, or selects its tab if it's already open. Does nothing if there's no definition. */
    public static void open(TooltipContent content) {
        if (tabPane == null || !content.hasDefinition()) {
            return;
        }
        for (Tab tab : tabPane.getTabs()) {
            if (content.key().equals(tab.getProperties().get(KEY))) {
                tabPane.getSelectionModel().select(tab);
                return;
            }
        }

        Text title = new Text(content.title() + "\n\n");
        title.getStyleClass().add(TITLE_STYLE_CLASS);
        TextFlow textFlow = new TextFlow(title);
        RichTextRenderer.appendTo(textFlow, content.definition());
        textFlow.maxWidthProperty().bind(tabPane.widthProperty().multiply(0.5));

        VBox centeredBox = new VBox(textFlow);
        centeredBox.setAlignment(Pos.CENTER);
        centeredBox.setFillWidth(true);
        centeredBox.setPadding(new Insets(10, 20, 10, 20));

        ScrollPane scrollPane = new ScrollPane(centeredBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setPannable(true);

        Tab tab = new Tab(content.title(), scrollPane);
        tab.getProperties().put(KEY, content.key());
        tabPane.getTabs().add(tab);
        tabPane.getSelectionModel().select(tab);
    }
}
