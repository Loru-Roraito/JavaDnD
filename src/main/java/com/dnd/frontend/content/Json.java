package com.dnd.frontend.content;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Small helpers to read and write the editors' data, tolerant of missing or odd values. */
final class Json {
    private Json() {}

    static String string(JsonObject data, String key) {
        JsonElement value = data.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    static int integer(JsonObject data, String key, int defaultValue) {
        JsonElement value = data.get(key);
        try {
            return value != null && value.isJsonPrimitive() ? (int) Math.round(value.getAsDouble()) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    static double decimal(JsonObject data, String key) {
        JsonElement value = data.get(key);
        try {
            return value != null && value.isJsonPrimitive() ? value.getAsDouble() : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static boolean bool(JsonObject data, String key) {
        JsonElement value = data.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean() && value.getAsBoolean();
    }

    /** An array of strings (an object gives its keys). */
    static List<String> strings(JsonObject data, String key) {
        List<String> values = new ArrayList<>();
        JsonElement value = data.get(key);
        if (value != null && value.isJsonArray()) {
            value.getAsJsonArray().forEach(element -> values.add(element.getAsString()));
        } else if (value != null && value.isJsonObject()) {
            values.addAll(value.getAsJsonObject().keySet());
        }
        return values;
    }

    static int[] ints(JsonObject data, String key) {
        JsonElement value = data.get(key);
        if (value == null || !value.isJsonArray()) {
            return null;
        }
        JsonArray array = value.getAsJsonArray();
        int[] values = new int[array.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = array.get(i).getAsInt();
        }
        return values;
    }

    static JsonObject object(JsonObject data, String key) {
        JsonElement value = data.get(key);
        return value != null && value.isJsonObject() ? value.getAsJsonObject() : new JsonObject();
    }

    static JsonArray array(Collection<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    static JsonArray array(int[] values) {
        JsonArray array = new JsonArray();
        for (int value : values) {
            array.add(value);
        }
        return array;
    }

    /** Sets the list, or removes the key if it's empty. */
    static void putList(JsonObject data, String key, Collection<String> values) {
        if (values == null || values.isEmpty()) {
            data.remove(key);
        } else {
            data.add(key, array(values));
        }
    }

    /** Sets the numbers, or removes the key if there are none. */
    static void putInts(JsonObject data, String key, int[] values) {
        if (values == null || values.length == 0) {
            data.remove(key);
        } else {
            data.add(key, array(values));
        }
    }

    /** Sets the number, or removes the key if it's 0. */
    static void putNonZero(JsonObject data, String key, int value) {
        if (value == 0) {
            data.remove(key);
        } else {
            data.addProperty(key, value);
        }
    }

    /** Sets the text, or removes the key if it's empty. */
    static void putText(JsonObject data, String key, String value) {
        if (value == null || value.isBlank()) {
            data.remove(key);
        } else {
            data.addProperty(key, value);
        }
    }
}
