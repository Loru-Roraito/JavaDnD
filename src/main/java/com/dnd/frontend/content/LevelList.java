package com.dnd.frontend.content;

import java.util.ArrayList;
import java.util.List;

import com.dnd.frontend.language.TranslationManager;

import javafx.scene.control.TextField;

/** A list of levels, e.g. the levels that give a feat: "4, 8, 12, 16, 19". */
class LevelList extends TextField {
    LevelList() {
        setPromptText(TranslationManager.getTranslation("LEVELS_PROMPT"));
    }

    int[] getLevels() {
        List<Integer> levels = new ArrayList<>();
        for (String part : getText().split("[,;\\s]+")) {
            if (part.isBlank()) {
                continue;
            }
            try {
                int level = Integer.parseInt(part.strip());
                if (level < 1 || level > 20) {
                    throw new NumberFormatException();
                }
                levels.add(level);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(TranslationManager.getTranslation("NOT_A_LEVEL") + ": " + part);
            }
        }
        return levels.stream().sorted().mapToInt(Integer::intValue).toArray();
    }

    void setLevels(int[] levels) {
        StringBuilder text = new StringBuilder();
        if (levels != null) {
            for (int level : levels) {
                if (!text.isEmpty()) {
                    text.append(", ");
                }
                text.append(level);
            }
        }
        setText(text.toString());
    }
}
