package com.dnd.frontend.content;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.dnd.frontend.Layouts;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.utils.items.ItemEntry;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * A list of entries like "4 ITEM_HANDAXE" (quantity and ID): each with a remove button,
 * and a field to add more ("4 Handaxe" + Enter). Unknown names become new IDs.
 */
class EntryList extends VBox {
    private final List<String> entries = new ArrayList<>();
    private final VBox rows = new VBox(3);
    private final KeyField field;
    private final java.util.Map<String, String> newNames = new java.util.LinkedHashMap<>();

    EntryList(Supplier<List<String>> ids, String newPrefix) {
        super(4);
        field = new KeyField("ADD_ITEM", ids, newPrefix);
        field.setOnKeyPressed(event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.ENTER) {
                add(field.getText(), ids, newPrefix);
                field.clear();
            }
        });
        getChildren().addAll(rows, field);
    }

    private void add(String text, Supplier<List<String>> ids, String newPrefix) {
        ItemEntry entry = ItemEntry.parse(text);
        if (entry.name().isEmpty()) {
            return;
        }
        String id = KeyField.toKey(entry.name(), ids.get(), newPrefix);
        if (!ids.get().contains(id) && !TranslationManager.hasTranslation(id)) {
            newNames.put(id, entry.name());
        }
        entries.add(entry.withName(id).toString());
        refresh();
    }

    List<String> getEntries() {
        return new ArrayList<>(entries);
    }

    void setEntries(List<String> values) {
        entries.clear();
        entries.addAll(values);
        refresh();
    }

    /** Names typed for IDs that didn't exist (they're saved as translations). */
    java.util.Map<String, String> getNewNames() {
        return newNames;
    }

    /** Names for new IDs read from pasted text, so they show as names instead of IDs. */
    void addNames(java.util.Map<String, String> names) {
        newNames.putAll(names);
        refresh();
    }

    void clear() {
        entries.clear();
        newNames.clear();
        field.clear();
        refresh();
    }

    private void refresh() {
        rows.getChildren().clear();
        for (String entry : new ArrayList<>(entries)) {
            ItemEntry parsed = ItemEntry.parse(entry);
            String name = newNames.getOrDefault(parsed.name(), TranslationManager.getTranslation(parsed.name()));
            Button remove = new Button("-");
            remove.setOnAction(_ -> {
                entries.remove(entry);
                refresh();
            });
            HBox row = Layouts.row();
            row.getChildren().addAll(remove, new Label(parsed.withName(name).toString()));
            rows.getChildren().add(row);
        }
    }
}
