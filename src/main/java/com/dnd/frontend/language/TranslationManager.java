package com.dnd.frontend.language;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;

public class TranslationManager {
    private static final Properties languageProperties = new Properties();
    private static final Map<String, String> translationToKey = new HashMap<>();
    private static final Map<String, List<String>> translationToKeys = new HashMap<>();
    private static String lang;

    public static void initialize(String language) {
        lang = language;
        PropertiesLoader.replace(languageProperties, PropertiesLoader.load("translations", language, true));

        translationToKey.clear(); // a refresh must not keep keys that no longer exist
        translationToKeys.clear();
        for (String key : languageProperties.stringPropertyNames()) {
            translationToKey.put(languageProperties.getProperty(key), key);
        }
        for (String key : new TreeSet<>(languageProperties.stringPropertyNames())) { // sorted: same order on every run
            translationToKeys.computeIfAbsent(languageProperties.getProperty(key), _ -> new ArrayList<>()).add(key);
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

    /** All the keys with the given translation (several keys can share one, e.g. DIVINATION and SPELL_DIVINATION). */
    public static List<String> getOriginals(String translation) {
        return translationToKeys.getOrDefault(translation, List.of());
    }

    /** Every translated text (names of spells, items, features, UI labels...). */
    public static List<String> getAllTranslations() {
        return new ArrayList<>(translationToKeys.keySet());
    }

    public static boolean hasTranslation(String key) {
        return key != null && languageProperties.containsKey(key);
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