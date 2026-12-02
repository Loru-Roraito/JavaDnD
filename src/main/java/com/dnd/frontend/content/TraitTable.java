package com.dnd.frontend.content;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.dnd.content.CustomContent;
import com.dnd.content.parsing.Parsed;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.NumericFields;
import com.dnd.frontend.language.TranslationManager;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * The features (traits) of a class, subclass, species, lineage or feat: one row each, with the level
 * it's gained at (if levels matter), its name and its description.
 *
 * <p>Each feature has an ID: the one it was loaded with, or a new one made of the owner's name and
 * the feature's name (BARBARIAN + "Rage" -> BARBARIAN_RAGE). A feature that already exists on its own
 * (EXTRA_ATTACK) is reused.
 */
class TraitTable extends VBox {
    private final boolean withLevels;
    private final VBox rows = new VBox(8);
    private final List<Row> rowList = new ArrayList<>();

    /** One feature. key is null for a new one. */
    private final class Row extends VBox {
        String key;
        final TextField level = new TextField();
        final TextField name = new TextField();
        final TextArea text = new TextArea();
        final Label keyLabel = new Label();

        Row(String key, int levelValue, String nameValue, String textValue) {
            super(3);
            this.key = key;
            level.setTextFormatter(NumericFields.digits(2));
            level.setPrefColumnCount(3);
            level.setPromptText(translate("LEVEL"));
            level.setText(withLevels ? String.valueOf(Math.max(levelValue, 0)) : "");
            name.setPromptText(translate("FEATURE_NAME"));
            name.setText(nameValue);
            text.setPromptText(translate("FEATURE_DESCRIPTION"));
            text.setText(textValue);
            text.setWrapText(true);
            text.setPrefRowCount(3);
            keyLabel.getStyleClass().add("hint-label");
            keyLabel.setText(key == null ? "" : key);

            Button remove = new Button("-");
            remove.setOnAction(_ -> {
                rowList.remove(this);
                rows.getChildren().remove(this);
            });
            Button up = new Button("↑");
            up.setOnAction(_ -> move(this, -1));
            HBox line = Layouts.row();
            if (withLevels) {
                line.getChildren().add(level);
            }
            HBox.setHgrow(name, Priority.ALWAYS);
            line.getChildren().addAll(name, keyLabel, up, remove);
            getChildren().addAll(line, text);
        }

        int levelValue() {
            String value = level.getText().strip();
            return value.isEmpty() ? 0 : Integer.parseInt(value);
        }
    }

    TraitTable(boolean withLevels) {
        super(6);
        this.withLevels = withLevels;
        Button add = new Button(translate("ADD_FEATURE"));
        add.setOnAction(_ -> add(null, withLevels ? 1 : 0, "", ""));
        getChildren().addAll(rows, add);
    }

    void clear() {
        rowList.clear();
        rows.getChildren().clear();
    }

    void add(String key, int level, String name, String text) {
        Row row = new Row(key, level, name, text);
        rowList.add(row);
        rows.getChildren().add(row);
    }

    private void move(Row row, int delta) {
        int index = rowList.indexOf(row);
        int target = index + delta;
        if (index < 0 || target < 0 || target >= rowList.size()) {
            return;
        }
        rowList.remove(index);
        rowList.add(target, row);
        rows.getChildren().setAll(rowList);
    }

    /** Fills the table with saved features: IDs and levels; names and descriptions from the language files. */
    void load(Map<String, Integer> traits) {
        clear();
        traits.forEach((key, level) -> add(key, level, CustomContent.name(key),
            com.dnd.content.CustomTexts.get("traitDescriptions", key)));
    }

    /** Fills the table with features read from a pasted text (new IDs, unless a feature with that name exists). */
    void load(List<Parsed.Trait> traits) {
        clear();
        for (Parsed.Trait trait : traits) {
            add(null, trait.level(), trait.name(), trait.text());
        }
    }

    /** IDs currently in the table (features that were loaded or already saved). */
    Set<String> keys() {
        Set<String> keys = new HashSet<>();
        for (Row row : rowList) {
            if (row.key != null) {
                keys.add(row.key);
            }
        }
        return keys;
    }

    /**
     * Gives an ID to the new features (ownerBase + name), saves the names and descriptions,
     * and returns the IDs with their levels, in the table's order.
     */
    Map<String, Integer> save(String ownerBase) throws IOException {
        Map<String, Integer> saved = new LinkedHashMap<>();
        Set<String> existing = CustomContent.allTraitIds();
        for (Row row : rowList) {
            String name = row.name.getText().strip();
            if (name.isEmpty()) {
                continue;
            }
            if (row.key == null) {
                String alone = CustomContent.normalize(name);
                String key = existing.contains(alone) ? alone : ownerBase + "_" + alone;
                String unique = key;
                for (int i = 2; saved.containsKey(unique); i++) {
                    unique = key + "_" + i;
                }
                row.key = unique;
                row.keyLabel.setText(unique);
            }
            CustomContent.saveTrait(row.key, name, row.text.getText());
            saved.put(row.key, row.levelValue());
        }
        return saved;
    }

    /** After "save as a copy": the features named after the old owner get IDs named after the new one. */
    void rebase(String oldBase, String newBase) {
        for (Row row : rowList) {
            if (row.key != null && row.key.startsWith(oldBase + "_")) {
                row.key = newBase + row.key.substring(oldBase.length());
                row.keyLabel.setText(row.key);
            }
        }
    }

    boolean isEmpty() {
        return rowList.isEmpty();
    }

    private static String translate(String key) {
        return TranslationManager.getTranslation(key);
    }
}
