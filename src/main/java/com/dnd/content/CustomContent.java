package com.dnd.content;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import com.dnd.backend.CustomContentFiles;
import com.dnd.backend.GroupManager;
import com.dnd.backend.ItemManager;
import com.dnd.backend.SpellManager;
import com.dnd.backend.TraitManager;
import com.dnd.frontend.language.DescriptionManager;
import com.dnd.frontend.language.Glossary;
import com.dnd.frontend.language.TranslationManager;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Saves, reads and deletes custom elements (items, classes, spells...) in the user's custom folder.
 *
 * <p>The app merges the custom files over the built-in ones, so an element saved here with the ID of a
 * built-in one replaces it, and deleting it brings the built-in one back.
 */
public final class CustomContent {
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    private CustomContent() {}

    // --- IDs ---

    /** "Thieves' Tools" -> "THIEVES_TOOLS" */
    public static String normalize(String name) {
        if (name == null) {
            return "";
        }
        return java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "") // accents
            .strip()
            .toUpperCase(Locale.ROOT)
            .replace("'", "")
            .replace("’", "")
            .replaceAll("[^A-Z0-9]+", "_")
            .replaceAll("^_+|_+$", "");
    }

    /** An ID for a new element: the type's prefix plus the name, e.g. CLASS_ + "Blood Hunter" -> CLASS_BLOOD_HUNTER. */
    public static String idFor(ContentType type, String name) {
        String normalized = normalize(name);
        if (normalized.isEmpty()) {
            return "";
        }
        return normalized.startsWith(type.prefix()) ? normalized : type.prefix() + normalized;
    }

    /** The ID without its type prefix (CLASS_BARBARIAN -> BARBARIAN), used to name the element's features. */
    public static String baseName(ContentType type, String id) {
        return id.startsWith(type.prefix()) ? id.substring(type.prefix().length()) : id;
    }

    // --- Reading (built-in and custom content together) ---

    /** IDs of all the elements of a type (for lineages and subclasses: of the given species / class). */
    public static List<String> ids(ContentType type, String parent) {
        if (type == ContentType.TRAIT) {
            return new ArrayList<>(allTraitIds());
        }
        JsonObject container = type.manager().getObject(type.containerPath(parent));
        List<String> ids = new ArrayList<>(container == null ? Set.of() : container.keySet());
        if (type == ContentType.ITEM) {
            ids.removeIf(id -> ItemManager.getInstance().getBoolean(id, "skip") || isCoin(id));
        }
        ids.sort(null);
        return ids;
    }

    private static boolean isCoin(String id) {
        return GroupManager.getInstance().getObject("money") != null
            && GroupManager.getInstance().getObject("money").has(id);
    }

    /** The element's data (a copy), or null if it doesn't exist. */
    public static JsonObject get(ContentType type, String parent, String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        String[] container = type.containerPath(parent);
        String[] path = Arrays.copyOf(container, container.length + 1);
        path[container.length] = id;
        return type.manager().getObject(path);
    }

    /** True if the element is (or overrides a built-in one) in the custom files. */
    public static boolean isCustom(ContentType type, String parent, String id) {
        try {
            JsonObject root = CustomContentFiles.readJson(jsonPath(type));
            JsonObject container = navigate(root, type.containerPath(parent), false);
            return container != null && container.has(id);
        } catch (IOException | IllegalStateException e) {
            return false;
        }
    }

    /** Name of an element in the current language ("" if it has none). */
    public static String name(String id) {
        return TranslationManager.hasTranslation(id) ? TranslationManager.getTranslation(id) : "";
    }

    /** Description of an element in the current language. */
    public static String description(ContentType type, String id) {
        return CustomTexts.get(type.descriptionFile(), type.descriptionKey(id));
    }

    // --- Writing ---

    /**
     * Saves an element: its data, its name and its description (in the current language).
     * The data replaces the whole element; null data saves only the texts.
     */
    public static void save(ContentType type, String parent, String id, JsonObject data, String name, String description)
            throws IOException {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Missing ID");
        }
        if (type.hasParent() && (parent == null || parent.isBlank())) {
            throw new IllegalArgumentException("Missing " + type.parentType().name().toLowerCase(Locale.ROOT));
        }
        if (data != null && data.equals(BuiltIn.get(type.jsonFile(), type.containerPath(parent), id))) {
            deleteData(type, parent, id); // same as the built-in element: nothing to keep
            data = null;
        }
        if (data != null) {
            Path path = jsonPath(type);
            JsonObject root = CustomContentFiles.readJson(path);
            navigate(root, type.containerPath(parent), true).add(id, data);
            CustomContentFiles.writeJson(path, root);
        }
        if (name != null) {
            CustomTexts.put(CustomTexts.TRANSLATIONS, id, name);
        }
        if (description != null) {
            CustomTexts.put(type.descriptionFile(), type.descriptionKey(id), description);
        }
    }

    /**
     * Deletes the custom version of an element, with its custom texts. A built-in element goes back
     * to its built-in version. Returns false if there was no custom data to delete.
     */
    public static boolean delete(ContentType type, String parent, String id) throws IOException {
        boolean found = deleteData(type, parent, id);
        CustomTexts.remove(CustomTexts.TRANSLATIONS, id);
        CustomTexts.remove(type.descriptionFile(), type.descriptionKey(id));
        return found;
    }

    /** Deletes only the custom data of an element, not its texts. Returns false if there was none. */
    public static boolean deleteData(ContentType type, String parent, String id) throws IOException {
        Path path = jsonPath(type);
        if (!Files.exists(path)) {
            return false;
        }
        JsonObject root = CustomContentFiles.readJson(path);
        String[] containerPath = type.containerPath(parent);
        JsonObject container = navigate(root, containerPath, false);
        boolean found = container != null && container.remove(id) != null;
        if (found) {
            removeEmptyObjects(root, containerPath);
            CustomContentFiles.writeJson(path, root);
        }
        return found;
    }

    /** True if the element exists in the app's own files (not only in the custom ones). */
    public static boolean isBuiltIn(ContentType type, String parent, String id) {
        return BuiltIn.has(type.jsonFile(), type.containerPath(parent), id);
    }

    /** Saves a translated name for an ID that has none yet (e.g. an item only mentioned in an equipment list). */
    public static void ensureName(String id, String name) throws IOException {
        if (id != null && !id.isBlank() && name != null && !name.isBlank() && !TranslationManager.hasTranslation(id)) {
            CustomTexts.put(CustomTexts.TRANSLATIONS, id, name);
        }
    }

    // --- Features (traits) ---

    /** Saves a feature's name and description. */
    public static void saveTrait(String id, String name, String description) throws IOException {
        CustomTexts.put(CustomTexts.TRANSLATIONS, id, name);
        CustomTexts.put(ContentType.TRAIT.descriptionFile(), id, description);
    }

    /**
     * Deletes the custom texts and data of features no element uses anymore
     * (e.g. after a feature was removed from a class). Built-in features are never touched.
     */
    public static void removeUnusedTraits(Collection<String> candidates) throws IOException {
        Set<String> used = usedTraitIds();
        for (String id : candidates) {
            if (id == null || used.contains(id) || BuiltIn.hasText(CustomTexts.TRANSLATIONS, id)
                    || BuiltIn.hasText(ContentType.TRAIT.descriptionFile(), id)) {
                continue;
            }
            CustomTexts.remove(CustomTexts.TRANSLATIONS, id);
            CustomTexts.remove(ContentType.TRAIT.descriptionFile(), id);
            delete(ContentType.TRAIT, null, id);
        }
    }

    /** IDs of the features used by classes, subclasses, species, lineages and feats, plus fighting styles. */
    public static Set<String> usedTraitIds() {
        Set<String> ids = new HashSet<>();
        GroupManager groups = GroupManager.getInstance();
        for (String section : List.of("classes", "species", "feats")) {
            JsonObject elements = groups.getObject(section);
            if (elements != null) {
                collectTraits(elements, ids);
            }
        }
        JsonObject styles = groups.getObject("fighting_styles");
        if (styles != null) {
            ids.addAll(styles.keySet());
        }
        return ids;
    }

    /** IDs of the features an element uses (in its "traits", and in those of its lineages or subclasses). */
    public static Set<String> traitIds(JsonObject element) {
        Set<String> ids = new HashSet<>();
        if (element != null) {
            collectTraits(element, ids);
        }
        return ids;
    }

    /** Every feature ID: the used ones, plus those with data in traits.json. */
    public static Set<String> allTraitIds() {
        Set<String> ids = new java.util.TreeSet<>(usedTraitIds());
        JsonObject traits = TraitManager.getInstance().getObject();
        if (traits != null) {
            ids.addAll(traits.keySet());
        }
        return ids;
    }

    private static void collectTraits(JsonObject node, Set<String> ids) {
        for (Map.Entry<String, JsonElement> entry : node.entrySet()) {
            JsonElement value = entry.getValue();
            if (entry.getKey().equals("traits")) {
                if (value.isJsonObject()) {
                    ids.addAll(value.getAsJsonObject().keySet());
                } else if (value.isJsonArray()) {
                    value.getAsJsonArray().forEach(element -> ids.add(element.getAsString()));
                }
            } else if (value.isJsonObject()) {
                collectTraits(value.getAsJsonObject(), ids);
            }
        }
    }

    // --- Reloading ---

    /** Reloads all the data and texts, so the rest of the app sees the changes. */
    public static void reloadAll() {
        GroupManager.getInstance().reload();
        ItemManager.getInstance().reload();
        SpellManager.getInstance().reload();
        TraitManager.getInstance().reload();
        TranslationManager.refresh();
        DescriptionManager.refresh();
        Glossary.refresh();
        listeners.forEach(Runnable::run);
    }

    /** Called after custom content changed (e.g. to refresh the lists of species and backgrounds). */
    public static void addListener(Runnable listener) {
        listeners.add(listener);
    }

    // --- Old custom files ---

    /**
     * Updates content saved by older versions: background descriptions in definitions_LANG.properties,
     * weapon masteries saved as translated text, armor categories saved as LIGHT_ARMOR instead of LIGHT_ARMORS.
     */
    public static void migrate() {
        try {
            for (String language : CustomContentFiles.languages()) {
                Path legacy = CustomContentFiles.propertiesFile("definitions", language);
                if (Files.exists(legacy)) {
                    Properties definitions = CustomContentFiles.readProperties(legacy);
                    Path glossary = CustomContentFiles.propertiesFile(CustomTexts.GLOSSARY, language);
                    Properties glossaryEntries = CustomContentFiles.readProperties(glossary);
                    for (String key : definitions.stringPropertyNames()) {
                        glossaryEntries.putIfAbsent(key + ".text", definitions.getProperty(key));
                    }
                    CustomContentFiles.writeProperties(glossary, glossaryEntries);
                    Files.delete(legacy);
                }
            }

            Path itemsPath = jsonPath(ContentType.ITEM);
            if (Files.exists(itemsPath)) {
                JsonObject items = CustomContentFiles.readJson(itemsPath);
                boolean changed = false;
                Set<String> masteries = Set.of(GroupManager.getInstance().getStrings("weapon_masteries"));
                for (String id : items.keySet()) {
                    JsonObject item = items.getAsJsonObject(id);
                    if (item.has("mastery") && !item.get("mastery").getAsString().isEmpty()
                            && !masteries.contains(item.get("mastery").getAsString())) {
                        String key = TranslationManager.getOriginal(item.get("mastery").getAsString());
                        item.addProperty("mastery", masteries.contains(key) ? key : "");
                        changed = true;
                    }
                    if (item.has("tags") && item.get("tags").isJsonArray()) {
                        com.google.gson.JsonArray tags = item.getAsJsonArray("tags");
                        for (int i = 0; i < tags.size(); i++) {
                            String tag = tags.get(i).getAsString();
                            if (tag.matches("(LIGHT|MEDIUM|HEAVY)_ARMOR")) {
                                tags.set(i, new com.google.gson.JsonPrimitive(tag + "S"));
                                changed = true;
                            }
                        }
                    }
                }
                if (changed) {
                    CustomContentFiles.writeJson(itemsPath, items);
                }
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Warning: could not update old custom content: " + e.getMessage());
        }
    }

    // --- Helpers ---

    private static Path jsonPath(ContentType type) {
        return CustomContentFiles.customDirectory().resolve(type.jsonFile());
    }

    /** Walks (and, if create is true, builds) the path of objects. Null if a step is missing. */
    private static JsonObject navigate(JsonObject root, String[] path, boolean create) {
        JsonObject node = root;
        for (String step : path) {
            JsonElement next = node.get(step);
            if (next == null || !next.isJsonObject()) {
                if (!create) {
                    return null;
                }
                JsonObject created = new JsonObject();
                node.add(step, created);
                next = created;
            }
            node = next.getAsJsonObject();
        }
        return node;
    }

    /** After a delete: drops the objects of the path that became empty (e.g. a class left with no custom subclass). */
    private static void removeEmptyObjects(JsonObject root, String[] path) {
        for (int depth = path.length; depth > 0; depth--) {
            JsonObject parent = navigate(root, Arrays.copyOf(path, depth - 1), false);
            if (parent == null) {
                return;
            }
            JsonElement child = parent.get(path[depth - 1]);
            if (child != null && child.isJsonObject() && child.getAsJsonObject().size() == 0) {
                parent.remove(path[depth - 1]);
            } else {
                return;
            }
        }
    }
}
