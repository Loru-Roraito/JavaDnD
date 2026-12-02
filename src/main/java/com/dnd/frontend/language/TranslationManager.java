package com.dnd.frontend.language;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class TranslationManager {
    private static final Properties languageProperties = new Properties();
    private static final Map<String, String> translationToKey = new HashMap<>();
    private static String lang;

    public static void initialize(String language) {
        lang = language;
        PropertiesLoader.replace(languageProperties, PropertiesLoader.load("translations", language, true));

        translationToKey.clear(); // a refresh must not keep keys that no longer exist
        for (String key : languageProperties.stringPropertyNames()) {
            translationToKey.put(languageProperties.getProperty(key), key);
        }
    }

    public static void refresh() {
        initialize(lang);
    }

    public static String getTranslation(String key) {
        if (key == null) {
            return "";
        }
        return languageProperties.getProperty(key, key);
    }

    public static String getOriginal(String translation) {
        return translationToKey.getOrDefault(translation, translation);
    }

    public static String[] getTranslations(String[] keys) {
        String[] translations = new String[keys.length];
        for (int i = 0; i < keys.length; i++) {
            translations[i] = getTranslation(keys[i]);
        }
        return translations;
    }

    public static String getLang() {
        return lang;
    }
}