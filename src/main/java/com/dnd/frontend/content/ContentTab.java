package com.dnd.frontend.content;

import java.util.function.Supplier;

import com.dnd.backend.CustomContentFiles;
import com.dnd.frontend.language.TranslationManager;

import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/**
 * The "Custom content" tab: editors for every kind of element, translations and the glossary.
 * Everything is saved in the user's custom folder (shown at the top), as JSON and .properties files
 * with the same format as the app's own resources, so they can also be copied into them.
 */
public class ContentTab extends Tab {
    public ContentTab() {
        setText(translate("CUSTOM_CONTENT"));
        setClosable(false);

        TabPane sections = new TabPane();
        sections.setSide(Side.LEFT);
        sections.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        section(sections, "ITEMS", ItemEditor::new);
        section(sections, "BACKGROUNDS", BackgroundEditor::new);
        section(sections, "FEATS", FeatEditor::new);
        section(sections, "SPECIES", SpeciesEditor::new);
        section(sections, "LINEAGES", LineageEditor::new);
        section(sections, "CLASSES", ClassEditor::new);
        section(sections, "SUBCLASSES", SubclassEditor::new);
        section(sections, "SPELLS", SpellEditor::new);
        section(sections, "FEATURES", FeatureEditor::new);
        section(sections, "TRANSLATIONS", TranslationEditor::new);
        section(sections, "GLOSSARY", GlossaryEditor::new);

        // Where the files are, selectable so it can be copied
        TextField folder = new TextField(CustomContentFiles.customDirectory().toString());
        folder.setEditable(false);
        HBox.setHgrow(folder, Priority.ALWAYS);
        HBox header = new HBox(8, new Label(translate("CUSTOM_FOLDER") + ":"), folder);
        header.getStyleClass().add("grid-pane");
        header.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        BorderPane root = new BorderPane(sections);
        root.setTop(header);
        setContent(root);
    }

    /** Adds a section; its editor is built the first time it's opened (the tab starts quickly). */
    private static void section(TabPane sections, String titleKey, Supplier<Node> editor) {
        Tab tab = new Tab(translate(titleKey));
        sections.getTabs().add(tab);
        Runnable build = () -> {
            if (tab.getContent() == null) {
                tab.setContent(editor.get());
            }
        };
        tab.selectedProperty().addListener((_, _, selected) -> {
            if (selected) {
                build.run();
            }
        });
        if (tab.isSelected()) {
            build.run();
        }
    }

    private static String translate(String key) {
        return TranslationManager.getTranslation(key);
    }
}
