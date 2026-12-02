package com.dnd.frontend.language;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import com.dnd.backend.CustomContentFiles;

/** Loads "baseName_language.properties" from the resources, optionally merged with the user's custom version. */
public final class PropertiesLoader {
    private PropertiesLoader() {}

    public static Properties load(String baseName, String language, boolean mergeCustom) {
        String fileName = baseName + "_" + language + ".properties";
        Properties properties = new Properties();

        try (InputStream input = PropertiesLoader.class.getResourceAsStream("/" + fileName)) {
            if (input == null) {
                System.err.println("Error: Resource not found: " + fileName);
            } else {
                properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            System.err.println("Error: Failed to load " + fileName + ": " + e.getMessage());
        }

        if (mergeCustom) {
            Path customFile = CustomContentFiles.customDirectory().resolve(fileName);
            if (Files.exists(customFile)) {
                try {
                    properties.putAll(CustomContentFiles.readProperties(customFile)); // custom overrides base
                } catch (IOException e) {
                    System.err.println("Error: Failed to load custom content from " + customFile);
                }
            }
        }
        return properties;
    }

    /** Replaces the contents of target, so a re-initialization doesn't keep stale keys. */
    static void replace(Properties target, Properties source) {
        target.clear();
        target.putAll(source);
    }
}
