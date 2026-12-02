package com.dnd.content;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.dnd.backend.CustomContentFiles;
import com.dnd.frontend.language.PropertiesLoader;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** The app's own data files, without the user's custom content (to tell built-in elements from custom ones). */
final class BuiltIn {
    private static final Map<String, JsonObject> files = new HashMap<>();

    private BuiltIn() {}

    static boolean has(String jsonFile, String[] containerPath, String id) {
        return get(jsonFile, containerPath, id) != null;
    }

    /** The built-in element, or null. */
    static JsonElement get(String jsonFile, String[] containerPath, String id) {
        JsonElement node = file(jsonFile);
        for (String step : containerPath) {
            if (node == null || !node.isJsonObject()) {
                return null;
            }
            node = node.getAsJsonObject().get(step);
        }
        return node != null && node.isJsonObject() ? node.getAsJsonObject().get(id) : null;
    }

    /** True if a built-in properties file (in any language) has the key. */
    static boolean hasText(String file, String key) {
        for (String language : CustomContentFiles.languages()) {
            if (PropertiesLoader.load(file, language, false).containsKey(key)) {
                return true;
            }
        }
        return false;
    }

    private static synchronized JsonObject file(String name) {
        return files.computeIfAbsent(name, BuiltIn::read);
    }

    private static JsonObject read(String name) {
        try (InputStream input = BuiltIn.class.getResourceAsStream("/" + name)) {
            if (input == null) {
                return new JsonObject();
            }
            try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        } catch (IOException | RuntimeException e) {
            return new JsonObject();
        }
    }
}
