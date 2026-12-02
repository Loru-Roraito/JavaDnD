package com.dnd.frontend.content;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;

import com.dnd.content.CustomContent;
import com.dnd.content.CustomTexts;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.language.Glossary;
import com.dnd.frontend.language.TranslationManager;

import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * The rules glossary (see Glossary): tooltip summaries, definitions, titles, aliases and link words,
 * for any ID (a condition, a rule, a class...). Per-language fields are in one tab per language;
 * alias and automatic links apply to all languages.
 */
class GlossaryEditor extends ScrollPane {
    private static final String FILE = CustomTexts.GLOSSARY;
    private static final String ENGLISH = "en";
    private static final String NO_LINK = "glossary.nolink";

    private final TextField search = new TextField();
    private final ListView<String> results = new ListView<>();
    private final TextField id = new TextField();
    private final KeyField alias = new KeyField("ALIAS", GlossaryEditor::allIds, "");
    private final CheckBox autolink = new CheckBox();
    private final Map<String, LanguageFields> languages = new LinkedHashMap<>();
    private final Label status = new Label();

    /** The fields of one language. */
    private static final class LanguageFields {
        final TextField title = new TextField();
        final TextArea summary = area(3);
        final TextArea text = area(8);
        final TextField terms = new TextField();
        final TextArea noLink = area(2);
    }

    GlossaryEditor() {
        search.setPromptText(translate("SEARCH_TEXT"));
        results.setPrefHeight(200);
        results.setCellFactory(_ -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item + "  —  " + Glossary.title(item));
            }
        });
        results.getSelectionModel().selectedItemProperty().addListener((_, _, selected) -> {
            if (selected != null) {
                show(selected);
            }
        });
        search.textProperty().addListener((_, _, _) -> filter());

        id.setPromptText(translate("GLOSSARY_ID_PROMPT"));
        Button open = new Button(translate("LOAD_SELECTED"));
        open.setOnAction(_ -> show(idFromField()));
        HBox idRow = Layouts.row();
        HBox.setHgrow(id, Priority.ALWAYS);
        idRow.getChildren().addAll(new Label(translate("ID")), id, open);

        autolink.setSelected(true);
        Form shared = new Form();
        shared.row("ALIAS", alias);
        shared.row("AUTOLINK", autolink);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox noLinkBox = new VBox(6);
        Languages.names().forEach((code, name) -> {
            LanguageFields fields = new LanguageFields();
            languages.put(code, fields);
            Form form = new Form();
            fields.title.setPromptText(translate("GLOSSARY_TITLE_PROMPT"));
            fields.terms.setPromptText(translate("GLOSSARY_TERMS_PROMPT"));
            form.row("TITLE", fields.title);
            form.row("SUMMARY", fields.summary);
            form.row("DEFINITION", fields.text);
            form.row("LINK_WORDS", fields.terms);
            tabs.getTabs().add(new Tab(name, form));
            Label label = new Label(name);
            noLinkBox.getChildren().addAll(label, fields.noLink);
        });

        Button save = new Button(translate("SAVE_ELEMENT"));
        save.setOnAction(_ -> save());
        Button reset = new Button(translate("RESET_TO_BUILT_IN"));
        reset.setOnAction(_ -> reset());
        HBox buttons = Layouts.row();
        buttons.getChildren().addAll(save, reset);

        Label noLinkTitle = new Label(translate("NEVER_LINKED"));
        noLinkTitle.getStyleClass().add("bold-label");
        Label noLinkHint = new Label(translate("NEVER_LINKED_HINT"));
        noLinkHint.setWrapText(true);
        noLinkHint.getStyleClass().add("hint-label");
        Button saveNoLink = new Button(translate("SAVE_ELEMENT"));
        saveNoLink.setOnAction(_ -> saveNoLink());

        Label hint = new Label(translate("GLOSSARY_HINT"));
        hint.setWrapText(true);
        hint.getStyleClass().add("hint-label");
        status.setWrapText(true);

        VBox box = new VBox(8, hint, search, results, idRow, shared, tabs, buttons, status,
            new javafx.scene.control.Separator(), noLinkTitle, noLinkHint, noLinkBox, saveNoLink);
        box.getStyleClass().add("grid-pane");
        setContent(box);
        setFitToWidth(true);

        CustomContent.addListener(this::filter);
        filter();
        loadNoLink();
    }

    /** IDs with a glossary entry, in any language. */
    private static List<String> entryIds() {
        TreeSet<String> ids = new TreeSet<>();
        for (String language : Languages.names().keySet()) {
            for (String key : CustomTexts.all(FILE, language).stringPropertyNames()) {
                int dot = key.lastIndexOf('.');
                if (dot > 0 && !key.startsWith("glossary.")) {
                    ids.add(key.substring(0, dot));
                }
            }
        }
        return new ArrayList<>(ids);
    }

    /** Every ID that can be an entry or an alias target: entries and everything with a name. */
    private static List<String> allIds() {
        TreeSet<String> ids = new TreeSet<>(entryIds());
        ids.addAll(CustomTexts.all(CustomTexts.TRANSLATIONS, CustomTexts.currentLanguage()).stringPropertyNames());
        return new ArrayList<>(ids);
    }

    private void filter() {
        String query = search.getText().strip().toLowerCase(Locale.ROOT);
        List<String> found = new ArrayList<>();
        for (String candidate : query.isEmpty() ? entryIds() : allIds()) {
            if (query.isEmpty() || candidate.toLowerCase(Locale.ROOT).contains(query)
                    || TranslationManager.getTranslation(candidate).toLowerCase(Locale.ROOT).contains(query)) {
                found.add(candidate);
            }
        }
        results.getItems().setAll(found);
    }

    /** The ID typed (or a name, turned into its ID). */
    private String idFromField() {
        String text = id.getText().strip();
        if (text.isEmpty()) {
            return "";
        }
        String original = TranslationManager.getOriginal(text);
        return original.equals(text) ? CustomContent.normalize(text) : original;
    }

    private void show(String entry) {
        if (entry.isEmpty()) {
            return;
        }
        id.setText(entry);
        String aliasValue = CustomTexts.get(FILE, entry + ".alias", ENGLISH);
        alias.setKey(aliasValue == null ? "" : aliasValue);
        String autolinkValue = CustomTexts.get(FILE, entry + ".autolink", ENGLISH);
        autolink.setSelected(autolinkValue == null || !autolinkValue.strip().equalsIgnoreCase("false"));
        languages.forEach((language, fields) -> {
            fields.title.setText(value(entry + ".title", language));
            fields.summary.setText(value(entry + ".summary", language));
            fields.text.setText(value(entry + ".text", language));
            fields.terms.setText(value(entry + ".terms", language));
        });
        status.setText("");
    }

    private static String value(String key, String language) {
        String value = CustomTexts.get(FILE, key, language);
        return value == null ? "" : value;
    }

    private void save() {
        String entry = idFromField();
        if (entry.isEmpty()) {
            status.setText(translate("SELECT_ELEMENT"));
            return;
        }
        try {
            CustomTexts.set(FILE, entry + ".alias", ENGLISH, alias.getText().isBlank() ? "" : alias.getKey());
            CustomTexts.set(FILE, entry + ".autolink", ENGLISH, autolink.isSelected() ? "" : "false");
            for (Map.Entry<String, LanguageFields> language : languages.entrySet()) {
                LanguageFields fields = language.getValue();
                CustomTexts.set(FILE, entry + ".title", language.getKey(), fields.title.getText().strip());
                CustomTexts.set(FILE, entry + ".summary", language.getKey(), fields.summary.getText().strip());
                CustomTexts.set(FILE, entry + ".text", language.getKey(), fields.text.getText().strip());
                CustomTexts.set(FILE, entry + ".terms", language.getKey(), fields.terms.getText().strip());
            }
            CustomContent.reloadAll();
            show(entry);
            status.setText(translate("SAVED_AS") + ": " + entry);
        } catch (IOException e) {
            status.setText(translate("FAILED_TO_SAVE") + ": " + e.getMessage());
        }
    }

    private void reset() {
        String entry = idFromField();
        if (entry.isEmpty()) {
            return;
        }
        try {
            for (String field : List.of(".alias", ".autolink", ".title", ".summary", ".text", ".terms")) {
                CustomTexts.remove(FILE, entry + field);
            }
            CustomContent.reloadAll();
            show(entry);
            status.setText(translate("RESTORED_BUILT_IN") + ": " + entry);
        } catch (IOException e) {
            status.setText(translate("FAILED_TO_DELETE") + ": " + e.getMessage());
        }
    }

    private void loadNoLink() {
        languages.forEach((language, fields) -> {
            Properties all = CustomTexts.all(FILE, language);
            fields.noLink.setText(all.getProperty(NO_LINK, ""));
        });
    }

    private void saveNoLink() {
        try {
            for (Map.Entry<String, LanguageFields> language : languages.entrySet()) {
                CustomTexts.set(FILE, NO_LINK, language.getKey(), language.getValue().noLink.getText().strip().replace("\n", " "));
            }
            CustomContent.reloadAll();
            status.setText(translate("SAVED_AS") + ": " + NO_LINK);
        } catch (IOException e) {
            status.setText(translate("FAILED_TO_SAVE") + ": " + e.getMessage());
        }
    }

    private static TextArea area(int rows) {
        TextArea area = new TextArea();
        area.setWrapText(true);
        area.setPrefRowCount(rows);
        return area;
    }

    private static String translate(String key) {
        return TranslationManager.getTranslation(key);
    }
}
