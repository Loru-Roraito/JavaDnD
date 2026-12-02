package com.dnd.frontend.content;

import java.util.ArrayList;
import java.util.List;

import com.dnd.frontend.language.TranslationManager;

import javafx.scene.control.TextField;

/**
 * One number per level (1 to 20), written as a list: "2, 2, 3, 3, 3, 4...".
 * Fewer than 20 numbers repeat the last one. Empty means "none".
 */
class LevelValues extends TextField {
    static final int LEVELS = 20;

    LevelValues() {
        setPromptText(TranslationManager.getTranslation("VALUES_PER_LEVEL_PROMPT"));
    }

    /** The 20 values, or null if the field is empty. Throws IllegalArgumentException for text that isn't numbers. */
    int[] getValues() {
        String text = getText().strip();
        if (text.isEmpty()) {
            return null;
        }
        List<Integer> numbers = new ArrayList<>();
        for (String part : text.split("[,;\\s]+")) {
            if (part.isEmpty()) {
                continue;
            }
            try {
                numbers.add(part.matches("[-—–]") ? 0 : Integer.parseInt(part.replace("+", "")));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(TranslationManager.getTranslation("NOT_A_NUMBER") + ": " + part);
            }
        }
        int[] values = new int[LEVELS];
        for (int i = 0; i < LEVELS; i++) {
            values[i] = numbers.isEmpty() ? 0 : numbers.get(Math.min(i, numbers.size() - 1));
        }
        return values;
    }

    void setValues(int[] values) {
        if (values == null || values.length == 0) {
            clear();
            return;
        }
        StringBuilder text = new StringBuilder();
        for (int value : values) {
            if (!text.isEmpty()) {
                text.append(", ");
            }
            text.append(value);
        }
        setText(text.toString());
    }
}
