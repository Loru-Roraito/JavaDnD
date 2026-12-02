package com.dnd.content.parsing;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Properties;

import com.dnd.content.CustomContent;
import com.dnd.frontend.language.PropertiesLoader;
import com.dnd.frontend.language.TranslationManager;

/**
 * Finds the ID of something named in a pasted text ("Calligrapher's Supplies" -> ITEM_CALLIGRAPHERS_SUPPLIES),
 * by comparing it with the names in the current language and in English (wikidot pages are in English).
 */
public final class NameLookup {
    private static Properties english;

    private NameLookup() {}

    /** Call after the translations changed. */
    public static void refresh() {
        english = null;
    }

    /** The ID among the candidates whose name matches the text (ignoring case, plurals, punctuation), or null. */
    public static String find(String text, Collection<String> candidates) {
        String wanted = CustomContent.normalize(text);
        if (wanted.isEmpty()) {
            return null;
        }
        for (String form : forms(wanted)) {
            for (String id : candidates) {
                if (matches(id, form, false)) {
                    return id;
                }
            }
        }
        // Second try, ignoring the final S of every word: "Artisan's Tools" = ARTISAN_TOOLS, "Musical Instrument" = MUSICAL_INSTRUMENTS
        for (String id : candidates) {
            if (matches(id, loose(wanted), true)) {
                return id;
            }
        }
        return null;
    }

    /** Like find, for every element of a list; the names that weren't found are added to missing (if not null). */
    public static List<String> findAll(Collection<String> texts, Collection<String> candidates, List<String> missing) {
        List<String> found = new ArrayList<>();
        for (String text : texts) {
            String id = find(text, candidates);
            if (id != null) {
                if (!found.contains(id)) {
                    found.add(id);
                }
            } else if (missing != null) {
                missing.add(text);
            }
        }
        return found;
    }

    /** The text, plus its singular forms ("HANDAXES" -> "HANDAXE", "HANDAX"). */
    private static List<String> forms(String normalized) {
        List<String> forms = new ArrayList<>(List.of(normalized));
        if (normalized.endsWith("IES")) {
            forms.add(normalized.substring(0, normalized.length() - 3) + "Y");
        }
        if (normalized.endsWith("S")) {
            forms.add(normalized.substring(0, normalized.length() - 1));
        }
        if (normalized.endsWith("ES")) {
            forms.add(normalized.substring(0, normalized.length() - 2));
        }
        return forms;
    }

    private static boolean matches(String id, String wanted, boolean loose) {
        List<String> names = new ArrayList<>();
        names.add(TranslationManager.getTranslation(id));
        String englishName = englishNames().getProperty(id);
        if (englishName != null) {
            names.add(englishName);
        }
        // The ID itself, without its prefix: ITEM_HERBALISM_KIT matches "Herbalism Kit"
        names.add(id.replaceFirst("^(ITEM|CLASS|SPECIES|BACKGROUND|FEAT|SPELL|SUBCLASS|LINEAGE|FIGHTING_STYLE)_", ""));
        names.add(id);
        for (String name : names) {
            String normalized = CustomContent.normalize(name);
            if ((loose ? loose(normalized) : normalized).equals(wanted)) {
                return true;
            }
        }
        return false;
    }

    /** THIEVES_TOOLS -> THIEVE_TOOL: words without their final S. */
    private static String loose(String normalized) {
        return normalized.replaceAll("S(_|$)", "$1");
    }

    private static Properties englishNames() {
        if (english == null) {
            english = PropertiesLoader.load("translations", "en", true);
        }
        return english;
    }
}
