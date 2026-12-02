package com.dnd.frontend.language;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;

import com.dnd.frontend.tooltip.RichText;

/**
 * The rules glossary: short tooltip texts and full definitions, keyed by ID.
 *
 * <p>IDs are the keys of translations_*.properties (BLINDED, RANGE, ...). Each entry lives in
 * glossary_LANG.properties and can have these fields, all optional:
 * <pre>
 * BLINDED.summary=Short text shown in the hover tooltip.
 * BLINDED.text=Full definition, shown in its own tab (F key, or click on a link).
 * BLINDED.title=Title of the definition tab (default: the translation of the ID).
 * BLINDED.terms=Other words that link here, comma separated (e.g. plurals, "Blinded condition").
 * BLINDED.autolink=false   (the entry is only linked by hand, with [[BLINDED]])
 * ABILITY_MODIFIER.alias=ABILITY_SCORE
 * glossary.nolink=Phrases that are never linked, comma separated (e.g. Spell Slot, Breath Weapon)
 * </pre>
 *
 * <p>Texts (glossary texts and spell/item/trait descriptions) are linked automatically: every
 * entry's title, title + "s" and terms become links (rules in {@link AutoLinker}). By hand:
 * [[ID]] or [[ID|shown text]] forces a link, [[|text]] keeps a homonym plain.
 *
 * <p>A field missing in a language falls back to the English file, so a new entry only has to
 * be written once to show up everywhere.
 */
public final class Glossary {
    private static final String FALLBACK_LANGUAGE = "en";
    private static final String SUMMARY = ".summary";
    private static final String TEXT = ".text";
    private static final String TITLE = ".title";
    private static final String ALIAS = ".alias";
    private static final String TERMS = ".terms";
    private static final String AUTOLINK = ".autolink";
    private static final String NO_LINK = "glossary.nolink";
    private static final String PLURAL_SUFFIX = "s";
    private static final int MAX_ALIAS_DEPTH = 5;

    private static String language = FALLBACK_LANGUAGE;
    private static Properties fallback = new Properties(); // glossary_en
    private static Properties local = new Properties();    // glossary_LANG (same as fallback for English)
    private static Properties fallbackTranslations = new Properties(); // translations_en, for English titles
    private static final Map<String, AutoLinker> linkers = new HashMap<>();
    private static final Map<String, Map<String, List<String>>> conflicts = new HashMap<>(); // language -> term -> IDs

    private Glossary() {}

    public static void initialize(String language) {
        Glossary.language = language;
        fallback = PropertiesLoader.load("glossary", FALLBACK_LANGUAGE, true);
        if (language.equals(FALLBACK_LANGUAGE)) {
            local = fallback;
        } else {
            local = PropertiesLoader.load("glossary", language, true);
            fallbackTranslations = PropertiesLoader.load("translations", FALLBACK_LANGUAGE, true);
        }
        linkers.clear(); // rebuilt on first use
        conflicts.clear();
    }

    /** Reloads the files, e.g. after custom content was saved. */
    public static void refresh() {
        initialize(language);
    }

    /**
     * Turns an ID, or a text shown to the user (a translation), into the ID of a glossary
     * entry, following aliases. Returns the given value if it's an ID with no entry,
     * and null if it's neither.
     */
    public static String resolve(String idOrText) {
        if (idOrText == null || idOrText.isBlank()) {
            return null;
        }
        String id = idOrText.strip();
        if (!exists(id)) {
            // Not an entry: maybe a translated text ("Blinded" -> BLINDED).
            // Several IDs can share a translation, so prefer one that has an entry.
            for (String candidate : TranslationManager.getOriginals(id)) {
                if (exists(candidate)) {
                    id = candidate;
                    break;
                }
            }
        }
        for (int depth = 0; depth < MAX_ALIAS_DEPTH; depth++) {
            String alias = get(id + ALIAS);
            if (alias == null) {
                break;
            }
            id = alias.strip();
        }
        if (exists(id) || TranslationManager.hasTranslation(id)) {
            return id;
        }
        return null;
    }

    /** Title of the entry: its explicit title, else the translation of the ID. */
    public static String title(String id) {
        String title = get(id + TITLE);
        return title != null ? title : TranslationManager.getTranslation(id);
    }

    public static RichText summary(String id) {
        return field(id, SUMMARY);
    }

    public static RichText text(String id) {
        return field(id, TEXT);
    }

    /** A text in the current language (e.g. a spell description), with its terms linked. */
    public static RichText parse(String text) {
        return linker(language).link(RichText.parse(text), null);
    }

    /** True if the entry has something to show (a tooltip or a definition). */
    public static boolean hasContent(String id) {
        return id != null && (hasSummary(id) || hasText(id));
    }

    public static boolean hasSummary(String id) {
        return !get(id + SUMMARY, "").isEmpty();
    }

    public static boolean hasText(String id) {
        return !get(id + TEXT, "").isEmpty();
    }

    /**
     * Terms claimed by several entries in a language, which are therefore never linked
     * automatically (fix by moving one to the other's .terms, or with glossary.nolink).
     */
    public static Map<String, List<String>> termConflicts(String language) {
        linker(language);
        return Collections.unmodifiableMap(conflicts.getOrDefault(language, Map.of()));
    }

    // --- Internals ---

    /** A field, linked with the terms of the language it's written in (an English fallback uses English terms). */
    private static RichText field(String id, String field) {
        String value = local.getProperty(id + field);
        String textLanguage = language;
        if (value == null) {
            value = fallback.getProperty(id + field, "");
            textLanguage = FALLBACK_LANGUAGE;
        }
        return linker(textLanguage).link(RichText.parse(value), id);
    }

    private static AutoLinker linker(String textLanguage) {
        return linkers.computeIfAbsent(textLanguage, Glossary::buildLinker);
    }

    private static AutoLinker buildLinker(String textLanguage) {
        boolean english = textLanguage.equals(FALLBACK_LANGUAGE);
        Properties own = english ? fallback : local;
        Properties translations = english && !language.equals(FALLBACK_LANGUAGE)
            ? fallbackTranslations
            : null; // null: the current language's translations

        Map<String, String> derived = new LinkedHashMap<>();  // from titles
        Map<String, String> explicit = new LinkedHashMap<>(); // from .terms (they win over titles)
        Map<String, List<String>> claims = new HashMap<>();
        for (String id : ids()) {
            if (!hasContent(id) || "false".equalsIgnoreCase(get(id + AUTOLINK, "true").strip())) {
                continue;
            }
            String title = own.getProperty(id + TITLE);
            if (title == null) {
                title = translations != null ? translations.getProperty(id, id) : TranslationManager.getTranslation(id);
            }
            title = title.replaceAll("\\s*\\[.*]$", ""); // "Help [Action]" -> "Help"
            for (String term : List.of(title, title + PLURAL_SUFFIX)) {
                derived.put(term, id);
                claims.computeIfAbsent(term, _ -> new ArrayList<>()).add(id);
            }
            for (String term : splitList(own.getProperty(id + TERMS, ""))) { // words of this language only
                explicit.put(term, id);
            }
        }

        Map<String, String> termToId = new HashMap<>();
        Map<String, List<String>> languageConflicts = new HashMap<>();
        for (Map.Entry<String, String> entry : derived.entrySet()) {
            List<String> owners = claims.get(entry.getKey());
            if (owners.size() > 1) {
                termToId.put(entry.getKey(), null); // ambiguous: never guessed
                languageConflicts.put(entry.getKey(), owners);
            } else {
                termToId.put(entry.getKey(), entry.getValue());
            }
        }
        termToId.putAll(explicit);
        languageConflicts.keySet().removeAll(explicit.keySet()); // settled by hand
        conflicts.put(textLanguage, languageConflicts);
        for (String phrase : splitList(own.getProperty(NO_LINK, ""))) {
            termToId.put(phrase, null);
        }
        addNamesContainingTerms(termToId, translations);
        return new AutoLinker(termToId);
    }

    /**
     * Names of spells, items, features... that contain a term ("Detect Magic", "Light Crossbow",
     * "Breath Weapon") are never linked, so the term inside them isn't either.
     * A name that is a term itself ("Darkness") still links.
     */
    private static void addNamesContainingTerms(Map<String, String> termToId, Properties translations) {
        AutoLinker terms = new AutoLinker(termToId);
        Iterable<String> names = translations != null
            ? translations.stringPropertyNames().stream().map(translations::getProperty).toList()
            : TranslationManager.getAllTranslations();
        for (String name : names) {
            if (name.strip().contains(" ") && !termToId.containsKey(name.strip()) && terms.containsTerm(name)) {
                termToId.put(name.strip(), null);
            }
        }
    }

    /** IDs of all entries, in both files. */
    private static TreeSet<String> ids() {
        TreeSet<String> ids = new TreeSet<>();
        for (Properties properties : List.of(fallback, local)) {
            for (String key : properties.stringPropertyNames()) {
                int dot = key.lastIndexOf('.');
                if (dot > 0 && !key.startsWith("glossary.")) {
                    ids.add(key.substring(0, dot));
                }
            }
        }
        return ids;
    }

    private static List<String> splitList(String list) {
        List<String> items = new ArrayList<>();
        for (String item : list.split(",")) {
            if (!item.isBlank()) {
                items.add(item.strip());
            }
        }
        return items;
    }

    /** A key in the current language, else in English. */
    private static String get(String key) {
        String value = local.getProperty(key);
        return value != null ? value : fallback.getProperty(key);
    }

    private static String get(String key, String defaultValue) {
        String value = get(key);
        return value != null ? value : defaultValue;
    }

    private static boolean exists(String id) {
        return get(id + SUMMARY) != null || get(id + TEXT) != null || get(id + TITLE) != null || get(id + ALIAS) != null;
    }
}
