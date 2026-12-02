package com.dnd.backend;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dnd.utils.observables.ObservableString;

/**
 * The character's appearance choices for the portrait, one string per key, so adding a layer or a color
 * needs no change to the save format.
 * Color keys ({@link PortraitCatalog.Tint#key()}, e.g. "COLOR_HAIR") hold "#rrggbb"; layer keys ({@link PortraitCatalog.Layer} names, e.g. "HAIR")
 * hold the variant number ("1", "2", ...). An empty value means "not chosen yet".
 */
public class Portrait {
    private final Map<String, ObservableString> values = new LinkedHashMap<>();

    public ObservableString get(String key) {
        return values.computeIfAbsent(key, _ -> new ObservableString(""));
    }

    public Map<String, String> toMap() {
        Map<String, String> map = new LinkedHashMap<>();
        values.forEach((key, value) -> {
            if (value.get() != null && !value.get().isEmpty()) {
                map.put(key, value.get());
            }
        });
        return map;
    }

    public void setAll(Map<String, String> map) {
        if (map != null) {
            map.forEach((key, value) -> get(key).set(value));
        }
    }

    public void copyFrom(Portrait other) {
        setAll(other.toMap());
    }
}
