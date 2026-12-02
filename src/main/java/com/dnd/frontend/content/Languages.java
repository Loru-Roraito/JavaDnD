package com.dnd.frontend.content;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dnd.backend.GroupManager;

/** The app's languages: code -> name shown to the user ("en" -> "English"). */
final class Languages {
    private Languages() {}

    static Map<String, String> names() {
        Map<String, String> names = new LinkedHashMap<>();
        GroupManager groups = GroupManager.getInstance();
        for (String name : groups.getStrings("languages")) {
            names.put(groups.getString("languages", name), name);
        }
        return names;
    }
}
