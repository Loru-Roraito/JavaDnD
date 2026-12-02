package com.dnd.backend;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.TreeSet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * File helpers shared by the custom content code, and the single place
 * where user-created content lives (both in development and in the jlinked build).
 */
public final class CustomContentFiles {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private CustomContentFiles() {}

    public static Path customDirectory() {
        return Path.of(System.getProperty("user.home"), ".javadnd", "custom");
    }

    /** Codes of the languages the app supports ("en", "it"...). */
    public static List<String> languages() {
        List<String> codes = new ArrayList<>();
        GroupManager groups = GroupManager.getInstance();
        for (String language : groups.getStrings("languages")) {
            codes.add(groups.getString("languages", language));
        }
        return codes;
    }

    /** "translations" + "it" -> the custom translations_it.properties */
    public static Path propertiesFile(String baseName, String language) {
        return customDirectory().resolve(baseName + "_" + language + ".properties");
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

    /**
     * Writes the keys in alphabetical order and without the date comment Properties.store adds,
     * so the files are easy to read, compare and copy into the resources.
     */
    public static void writeProperties(Path path, Properties properties) throws IOException {
        Files.createDirectories(path.getParent());
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            for (String key : new TreeSet<>(properties.stringPropertyNames())) {
                writer.write(escapedLine(key, properties.getProperty(key)));
            }
        }
    }

    /** One "key=value" line, escaped the way Properties.load expects it. */
    private static String escapedLine(String key, String value) throws IOException {
        Properties single = new Properties();
        single.setProperty(key, value);
        StringWriter out = new StringWriter();
        single.store(out, null);
        StringBuilder line = new StringBuilder();
        for (String row : out.toString().split("\\R")) {
            if (!row.startsWith("#") && !row.isEmpty()) {
                line.append(row).append(System.lineSeparator());
            }
        }
        return line.toString();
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
