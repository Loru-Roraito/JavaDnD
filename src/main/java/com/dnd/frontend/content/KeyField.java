package com.dnd.frontend.content;

import java.util.List;
import java.util.function.Supplier;

import com.dnd.content.CustomContent;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tooltip.SuggestionTextField;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * A text field for an ID: shows (and suggests) names, gives back IDs.
 * A name that isn't known becomes a new ID (prefix + the name, e.g. "Spyglass" -> ITEM_SPYGLASS).
 */
class KeyField extends SuggestionTextField {
    private final ObservableList<String> names;
    private final Supplier<List<String>> ids;
    private final String newPrefix;

    KeyField(String promptKey, Supplier<List<String>> ids, String newPrefix) {
        this(promptKey, ids, newPrefix, FXCollections.observableArrayList());
    }

    private KeyField(String promptKey, Supplier<List<String>> ids, String newPrefix, ObservableList<String> names) {
        super(TranslationManager.getTranslation(promptKey), names);
        this.names = names;
        this.ids = ids;
        this.newPrefix = newPrefix;
        refresh();
        focusedProperty().addListener((_, _, focused) -> {
            if (focused) {
                refresh(); // the choices can change while the app runs (new custom content)
            }
        });
    }

    void refresh() {
        names.setAll(TranslationManager.getTranslations(ids.get().toArray(String[]::new)));
    }

    /** The ID for the text ("" if empty). */
    String getKey() {
        return toKey(getText(), ids.get(), newPrefix);
    }

    void setKey(String id) {
        setText(id == null || id.isBlank() ? "" : TranslationManager.getTranslation(id));
    }

    /** True if the text is a name that isn't known yet. */
    boolean isNew() {
        String text = getText().strip();
        return !text.isEmpty() && !ids.get().contains(getKey()) && !TranslationManager.hasTranslation(getKey());
    }

    static String toKey(String text, List<String> ids, String newPrefix) {
        String strip = text == null ? "" : text.strip();
        if (strip.isEmpty()) {
            return "";
        }
        if (ids.contains(strip)) {
            return strip; // already an ID
        }
        for (String id : TranslationManager.getOriginals(strip)) {
            if (ids.contains(id)) {
                return id;
            }
        }
        String original = TranslationManager.getOriginal(strip);
        if (!original.equals(strip)) {
            return original;
        }
        String normalized = CustomContent.normalize(strip);
        return normalized.startsWith(newPrefix) ? normalized : newPrefix + normalized;
    }
}
