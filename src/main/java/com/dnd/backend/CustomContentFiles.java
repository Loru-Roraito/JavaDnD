package com.dnd.backend;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * File helpers shared by the custom content writers, and the single place
 * where user-created content lives (both in development and in the jlinked build).
 */
public final class CustomContentFiles {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private CustomContentFiles() {}

    public static Path customDirectory() {
        return Path.of(System.getProperty("user.home"), ".javadnd", "custom");
    }

    public static JsonObject readJson(Path path) throws IOException {
        if (!Files.exists(path)) {
            return new JsonObject();
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    public static void writeJson(Path path, JsonObject root) throws IOException {
        Files.createDirectories(path.getParent());
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            GSON.toJson(root, writer);
        }
    }

    public static Properties readProperties(Path path) throws IOException {
        Properties properties = new Properties();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        }
        return properties;
    }

    public static void writeProperties(Path path, Properties properties) throws IOException {
        Files.createDirectories(path.getParent());
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            properties.store(writer, null);
        }
    }

    public static void upsertProperty(Path path, String key, String value) throws IOException {
        Properties properties = readProperties(path);
        properties.setProperty(key, value);
        writeProperties(path, properties);
    }

    public static void removeProperty(Path path, String key) throws IOException {
        if (!Files.exists(path)) {
            return;
        }
        Properties properties = readProperties(path);
        if (properties.remove(key) != null) {
            writeProperties(path, properties);
        }
    }

    public static String getProperty(Path path, String key, String defaultValue) throws IOException {
        return readProperties(path).getProperty(key, defaultValue);
    }
}
