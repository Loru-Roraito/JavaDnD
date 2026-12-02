package com.dnd.backend;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

public abstract class Manager {
    protected JsonObject rootNode;

    protected abstract String getJsonFileName();

    /** Reads the file again (with the user's custom content), e.g. after custom content was saved. */
    public void reload() {
        initialize();
        onReload();
    }

    /** Clears whatever a subclass computed from the data. */
    protected void onReload() {}

    public void initialize() {
        String fileName = getJsonFileName();
        InputStream inputStream = Manager.class.getResourceAsStream("/" + fileName);
        if (inputStream == null) {
            throw new IllegalStateException("Resource not found on the runtime classpath: /" + fileName);
        }

        try (inputStream; Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
            rootNode = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | JsonParseException e) {
            System.err.println("Error: Failed to load " + fileName);
            rootNode = new JsonObject();
            return;
        }

        // Merge the user's custom content, if any
        Path customFile = CustomContentFiles.customDirectory().resolve(fileName);
        if (Files.exists(customFile)) {
            try (Reader reader = Files.newBufferedReader(customFile, StandardCharsets.UTF_8)) {
                mergeJsonObjects(rootNode, JsonParser.parseReader(reader).getAsJsonObject());
            } catch (IOException | JsonParseException | IllegalStateException e) {
                System.err.println("Error: Failed to load custom content from " + customFile);
            }
        }
    }

    private void mergeJsonObjects(JsonObject base, JsonObject custom) {
        for (String key : custom.keySet()) {
            JsonElement customElement = custom.get(key);
            JsonElement baseElement = base.get(key);

            if (baseElement != null && baseElement.isJsonObject() && customElement.isJsonObject()) {
                // Both are objects: merge recursively
                mergeJsonObjects(baseElement.getAsJsonObject(), customElement.getAsJsonObject());
            } else {
                // New key, array, primitive or type mismatch: the custom version wins
                base.add(key, customElement);
            }
        }
    }

    /** Walks the path from the root; null if any step is missing, null, or "RANDOM". */
    private JsonElement resolve(String... path) {
        JsonElement node = rootNode;
        for (String key : path) {
            if (key == null || key.equals("RANDOM") || node == null || !node.isJsonObject()) {
                return null;
            }
            node = node.getAsJsonObject().get(key);
        }
        return node;
    }

    public String getString(String... path) {
        JsonElement node = resolve(path);
        if (node == null) {
            return "";
        }
        if (node.isJsonPrimitive() && node.getAsJsonPrimitive().isString()) {
            return node.getAsString();
        }
        System.err.println("Warning: Expected a string at " + String.join(".", path));
        return "";
    }

    public int getInt(String... path) {
        JsonElement node = resolve(path);
        if (node == null) {
            return 0;
        }
        if (node.isJsonPrimitive() && node.getAsJsonPrimitive().isNumber()) {
            return node.getAsInt();
        }
        System.err.println("Warning: Expected an integer at " + String.join(".", path));
        return 0;
    }

    public boolean getBoolean(String... path) {
        JsonElement node = resolve(path);
        if (node == null) {
            return false;
        }
        if (node.isJsonPrimitive() && node.getAsJsonPrimitive().isBoolean()) {
            return node.getAsBoolean();
        }
        System.err.println("Warning: Expected a boolean at " + String.join(".", path));
        return false;
    }

    /** Object nodes give their keys, array nodes their values. */
    public String[] getStrings(String... path) {
        JsonElement node = resolve(path);
        if (node == null) {
            return new String[0];
        }
        if (node.isJsonObject()) {
            return node.getAsJsonObject().keySet().toArray(String[]::new);
        }
        if (node.isJsonArray()) {
            List<String> values = new ArrayList<>();
            for (JsonElement element : node.getAsJsonArray()) {
                values.add(element.getAsString());
            }
            return values.toArray(String[]::new);
        }
        return new String[0];
    }

    /** Object nodes give their keys, array nodes their values. */
    public int[] getInts(String... path) {
        JsonElement node = resolve(path);
        if (node == null) {
            return new int[0];
        }
        if (node.isJsonObject()) {
            return node.getAsJsonObject().keySet().stream().mapToInt(Integer::parseInt).toArray();
        }
        if (node.isJsonArray()) {
            JsonArray array = node.getAsJsonArray();
            int[] values = new int[array.size()];
            for (int i = 0; i < values.length; i++) {
                values[i] = array.get(i).getAsInt();
            }
            return values;
        }
        return new int[0];
    }

    /** Object nodes give their keys, array nodes their values. */
    public Boolean[] getBooleans(String... path) {
        JsonElement node = resolve(path);
        if (node == null) {
            return new Boolean[0];
        }
        if (node.isJsonObject()) {
            return node.getAsJsonObject().keySet().stream().map(Boolean::valueOf).toArray(Boolean[]::new);
        }
        if (node.isJsonArray()) {
            JsonArray array = node.getAsJsonArray();
            Boolean[] values = new Boolean[array.size()];
            for (int i = 0; i < values.length; i++) {
                values[i] = array.get(i).getAsBoolean();
            }
            return values;
        }
        return new Boolean[0];
    }

    /** A copy of the object at the given path (changing it doesn't change the data), or null if there is none. */
    public JsonObject getObject(String... path) {
        JsonElement node = resolve(path);
        return node != null && node.isJsonObject() ? node.getAsJsonObject().deepCopy() : null;
    }

    /** Names of all top-level entries (items, spells, traits...). */
    protected String[] getRootKeys() {
        return rootNode.keySet().toArray(String[]::new);
    }
}
