package com.dnd.content;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;

import com.dnd.backend.CustomContentFiles;
import com.dnd.frontend.language.PropertiesLoader;
import com.dnd.frontend.language.TranslationManager;

/**
 * Reads and writes the texts of custom content (names, descriptions, glossary entries),
 * in files like translations_en.properties, one per language.
 *
 * <p>The editor works in the language the app was started with. When a text is saved:
 * <ul>
 * <li>the current language gets it;</li>
 * <li>every other language that has no text for that key yet gets a copy, so the element never
 *     shows a raw ID there. The copy is a placeholder: it's replaced the next time the text is
 *     changed, until it's translated (in the Translations section);</li>
 * <li>for the glossary, which already falls back to English, only English gets the copy.</li>
 * </ul>
 * A text equal to the built-in one isn't written, so the custom files only hold real changes.
 */
public final class CustomTexts {
    public static final String TRANSLATIONS = "translations";
    public static final String GLOSSARY = "glossary";
    private static final String FALLBACK_LANGUAGE = "en";

    private CustomTexts() {}

    public static String currentLanguage() {
        String language = TranslationManager.getLang();
        return language != null ? language : FALLBACK_LANGUAGE;
    }

    /** The text as the app sees it in that language (built-in + custom), or null. */
    public static String get(String file, String key, String language) {
        return PropertiesLoader.load(file, language, true).getProperty(key);
    }

    /** The text in the current language, or "" if there is none. */
    public static String get(String file, String key) {
        String value = get(file, key, currentLanguage());
        return value != null ? value : "";
    }

    /** The built-in text, ignoring custom content, or null. */
    public static String builtIn(String file, String key, String language) {
        return PropertiesLoader.load(file, language, false).getProperty(key);
    }

    /** True if the user's custom file of that language has the key. */
    public static boolean isCustom(String file, String key, String language) {
        try {
            return CustomContentFiles.readProperties(CustomContentFiles.propertiesFile(file, language)).containsKey(key);
        } catch (IOException e) {
            return false;
        }
    }

    /** Saves a text written in the current language (see the class comment for the other languages). */
    public static void put(String file, String key, String value) throws IOException {
        String current = currentLanguage();
        String clean = value == null ? "" : value.strip();
        String previous = get(file, key, current);
        for (String language : CustomContentFiles.languages()) {
            if (language.equals(current)) {
                set(file, key, language, clean);
                continue;
            }
            if (file.equals(GLOSSARY) && !language.equals(FALLBACK_LANGUAGE)) {
                continue; // the glossary falls back to English by itself
            }
            String existing = get(file, key, language);
            if (existing == null || existing.equals(previous)) { // missing, or still a copy of the old text
                set(file, key, language, clean);
            }
        }
    }

    /** Saves a text in one language only. An empty text, or one equal to the built-in one, removes the custom text. */
    public static void set(String file, String key, String language, String value) throws IOException {
        Path path = CustomContentFiles.propertiesFile(file, language);
        String builtIn = builtIn(file, key, language);
        if (value == null || value.equals(builtIn) || (value.isEmpty() && builtIn == null)) {
            CustomContentFiles.removeProperty(path, key);
        } else {
            CustomContentFiles.upsertProperty(path, key, value);
        }
    }

    /** Removes the custom text in every language (the built-in one, if any, comes back). */
    public static void remove(String file, String key) throws IOException {
        for (String language : CustomContentFiles.languages()) {
            CustomContentFiles.removeProperty(CustomContentFiles.propertiesFile(file, language), key);
        }
    }

    /** All the keys of a file in a language (built-in + custom). */
    public static Properties all(String file, String language) {
        return PropertiesLoader.load(file, language, true);
    }
}
