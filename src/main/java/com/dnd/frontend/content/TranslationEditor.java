package com.dnd.frontend.content;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

import com.dnd.backend.CustomContentFiles;
import com.dnd.content.CustomContent;
import com.dnd.content.CustomTexts;
import com.dnd.content.parsing.NameLookup;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tooltip.TooltipComboBox;

import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Translations: every text of the app (names, descriptions, labels), side by side in all languages.
 * Changes go to the custom files; emptying a field brings back the built-in text.
 */
class TranslationEditor extends ScrollPane {
    private static final List<String> FILES = List.of(
        CustomTexts.TRANSLATIONS, "itemDescriptions", "traitDescriptions", "spellDescriptions", "spellMaterials");
    private static final int MAX_RESULTS = 300;

    private final TooltipComboBox file = new TooltipComboBox(FXCollections.observableArrayList(FILES), false);
    private final TextField search = new TextField();
    private final CheckBox onlyCustom = new CheckBox(translate("ONLY_CUSTOM"));
    private final CheckBox onlyUntranslated = new CheckBox(translate("ONLY_UNTRANSLATED"));
    private final ListView<String> results = new ListView<>();
    private final TextField key = new TextField();
    private final Map<String, TextArea> fields = new LinkedHashMap<>();
    private final Map<String, Label> labels = new LinkedHashMap<>();
    private final Label status = new Label();
    private Map<String, Properties> texts = new LinkedHashMap<>(); // language -> all the texts of the file

    TranslationEditor() {
        file.setValue(CustomTexts.TRANSLATIONS);
        search.setPromptText(translate("SEARCH_TEXT"));
        HBox filters = Layouts.row();
        HBox.setHgrow(search, Priority.ALWAYS);
        filters.getChildren().addAll(file, search, onlyCustom, onlyUntranslated);

        results.setPrefHeight(220);
        results.setCellFactory(_ -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String value = texts.getOrDefault(CustomTexts.currentLanguage(), new Properties()).getProperty(item, "");
                    setText(item + "  —  " + (value.length() > 80 ? value.substring(0, 80) + "…" : value));
                }
            }
        });
        results.getSelectionModel().selectedItemProperty().addListener((_, _, selected) -> {
            if (selected != null) {
                show(selected);
            }
        });

        key.setPromptText(translate("TRANSLATION_KEY_PROMPT"));
        Button open = new Button(translate("LOAD_SELECTED"));
        open.setOnAction(_ -> show(key.getText().strip()));
        HBox keyRow = Layouts.row();
        HBox.setHgrow(key, Priority.ALWAYS);
        keyRow.getChildren().addAll(new Label(translate("ID")), key, open);

        VBox languageFields = new VBox(6);
        Languages.names().forEach((code, name) -> {
            Label label = new Label(name);
            label.getStyleClass().add("bold-label");
            TextArea area = new TextArea();
            area.setWrapText(true);
            area.setPrefRowCount(3);
            labels.put(code, label);
            fields.put(code, area);
            languageFields.getChildren().addAll(label, area);
        });

        Button save = new Button(translate("SAVE_ELEMENT"));
        save.setOnAction(_ -> save());
        Button reset = new Button(translate("RESET_TO_BUILT_IN"));
        reset.setOnAction(_ -> reset());
        HBox buttons = Layouts.row();
        buttons.getChildren().addAll(save, reset);
        status.setWrapText(true);

        Label hint = new Label(translate("TRANSLATIONS_HINT"));
        hint.setWrapText(true);
        hint.getStyleClass().add("hint-label");

        VBox box = new VBox(8, hint, filters, results, keyRow, languageFields, buttons, status);
        box.getStyleClass().add("grid-pane");
        setContent(box);
        setFitToWidth(true);

        file.valueProperty().addListener((_, _, _) -> reload());
        search.textProperty().addListener((_, _, _) -> filter());
        onlyCustom.selectedProperty().addListener((_, _, _) -> filter());
        onlyUntranslated.selectedProperty().addListener((_, _, _) -> filter());
        CustomContent.addListener(this::reload);
        reload();
    }

    private void reload() {
        texts = new LinkedHashMap<>();
        for (String language : Languages.names().keySet()) {
            texts.put(language, CustomTexts.all(file.getValue(), language));
        }
        filter();
    }

    private void filter() {
        String query = search.getText().strip().toLowerCase(Locale.ROOT);
        Set<String> keys = new TreeSet<>();
        texts.values().forEach(properties -> keys.addAll(properties.stringPropertyNames()));
        Set<String> custom = onlyCustom.isSelected() ? customKeys() : null;
        List<String> found = new ArrayList<>();
        for (String candidate : keys) {
            if (custom != null && !custom.contains(candidate)) {
                continue;
            }
            if (onlyUntranslated.isSelected() && !isUntranslated(candidate)) {
                continue;
            }
            if (!query.isEmpty() && !matches(candidate, query)) {
                continue;
            }
            found.add(candidate);
            if (found.size() >= MAX_RESULTS) {
                break;
            }
        }
        results.getItems().setAll(found);
    }

    private boolean matches(String candidate, String query) {
        if (candidate.toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        for (Properties properties : texts.values()) {
            String value = properties.getProperty(candidate);
            if (value != null && value.toLowerCase(Locale.ROOT).contains(query)) {
                return true;
            }
        }
        return false;
    }

    /** Missing in a language, or the same text as in another language (a copy waiting for a translation). */
    private boolean isUntranslated(String candidate) {
        Set<String> values = new HashSet<>();
        for (Properties properties : texts.values()) {
            String value = properties.getProperty(candidate);
            if (value == null || !values.add(value)) {
                return true;
            }
        }
        return false;
    }

    private Set<String> customKeys() {
        Set<String> keys = new HashSet<>();
        for (String language : texts.keySet()) {
            try {
                keys.addAll(CustomContentFiles.readProperties(CustomContentFiles.propertiesFile(file.getValue(), language)).stringPropertyNames());
            } catch (IOException e) {
                // no custom file
            }
        }
        return keys;
    }

    private void show(String id) {
        if (id.isEmpty()) {
            return;
        }
        key.setText(id);
        for (String language : fields.keySet()) {
            String value = texts.get(language).getProperty(id);
            fields.get(language).setText(value == null ? "" : value);
            String state = CustomTexts.isCustom(file.getValue(), id, language) ? "CUSTOM_ELEMENT"
                : value == null ? "MISSING" : "BUILT_IN_ELEMENT";
            labels.get(language).setText(Languages.names().get(language) + " (" + translate(state) + ")");
        }
        status.setText("");
    }

    private void save() {
        String id = key.getText().strip();
        if (id.isEmpty()) {
            status.setText(translate("SELECT_ELEMENT"));
            return;
        }
        try {
            for (Map.Entry<String, TextArea> entry : fields.entrySet()) {
                CustomTexts.set(file.getValue(), id, entry.getKey(), entry.getValue().getText().strip());
            }
            CustomContent.reloadAll();
            NameLookup.refresh();
            show(id);
            status.setText(translate("SAVED_AS") + ": " + id);
        } catch (IOException e) {
            status.setText(translate("FAILED_TO_SAVE") + ": " + e.getMessage());
        }
    }

    private void reset() {
        String id = key.getText().strip();
        if (id.isEmpty()) {
            return;
        }
        try {
            CustomTexts.remove(file.getValue(), id);
            CustomContent.reloadAll();
            show(id);
            status.setText(translate("RESTORED_BUILT_IN") + ": " + id);
        } catch (IOException e) {
            status.setText(translate("FAILED_TO_DELETE") + ": " + e.getMessage());
        }
    }

    private static String translate(String key) {
        return TranslationManager.getTranslation(key);
    }
}
