package com.dnd.content;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.dnd.backend.CustomContentFiles;
import com.dnd.backend.GroupManager;
import com.dnd.backend.ItemManager;
import com.dnd.frontend.language.PropertiesLoader;
import com.google.gson.JsonObject;

/** The IDs the editors offer as choices (abilities, skills, tools...), always read from the current data. */
public final class ContentLists {
    public static final List<String> ARMOR_CATEGORIES = List.of("LIGHT_ARMORS", "MEDIUM_ARMORS", "HEAVY_ARMORS", "SHIELDS");
    public static final List<String> SIZES = List.of("TINY", "SMALL", "MEDIUM", "LARGE", "HUGE", "GARGANTUAN");
    public static final List<String> CREATURE_TYPES = List.of(
        "ABERRATION", "BEAST", "CELESTIAL", "CONSTRUCT", "DRAGON", "ELEMENTAL", "FEY", "FIEND",
        "GIANT", "HUMANOID", "MONSTROSITY", "OOZE", "PLANT", "UNDEAD");
    public static final List<String> SCHOOLS = List.of(
        "ABJURATION", "CONJURATION", "DIVINATION", "ENCHANTMENT", "EVOCATION", "ILLUSION", "NECROMANCY", "TRANSMUTATION");
    public static final List<String> CASTING_TIMES = List.of("ACTION", "BONUS_ACTION", "REACTION", "MINUTE", "HOUR");
    public static final List<String> DURATIONS = List.of("INSTANTANEOUS", "ROUND", "MINUTE", "HOUR", "DAY", "DISPELLED", "SPECIAL");
    public static final List<String> FEAT_TYPES = List.of("ORIGIN", "GENERAL", "EPIC_BOON", "FIGHTING_STYLE", "NONE");
    public static final List<String> PREPARATION_CHANGES = List.of("LONG_REST", "LEVEL_UP");

    private ContentLists() {}

    private static GroupManager groups() {
        return GroupManager.getInstance();
    }

    public static List<String> abilities() {
        return List.of(groups().getStrings("abilities"));
    }

    public static List<String> skills() {
        return List.of(groups().getStrings("skills"));
    }

    public static List<String> classes() {
        return List.of(groups().getStrings("classes"));
    }

    public static List<String> species() {
        return List.of(groups().getStrings("species"));
    }

    public static List<String> feats() {
        return List.of(groups().getStrings("feats"));
    }

    public static List<String> weaponCategories() {
        return List.of(groups().getStrings("weapon categories"));
    }

    public static List<String> money() {
        return List.of(groups().getStrings("money"));
    }

    /** Tools and sets of tools: TOOL items, plus every tool the classes and backgrounds give. */
    public static List<String> tools() {
        Set<String> tools = new LinkedHashSet<>(Arrays.asList(ItemManager.getInstance().getTools()));
        for (String background : groups().getStrings("backgrounds")) {
            String tool = groups().getString("backgrounds", background, "tool");
            if (!tool.isEmpty()) {
                tools.add(tool);
            }
        }
        for (String classe : classes()) {
            tools.addAll(Arrays.asList(groups().getStrings("classes", classe, "tools")));
            tools.addAll(Arrays.asList(groups().getStrings("classes", classe, "extra_tools")));
        }
        for (String set : groups().getStrings("sets")) {
            List<String> members = Arrays.asList(groups().getStrings("sets", set));
            if (members.stream().anyMatch(tools::contains) || set.endsWith("TOOLS") || set.contains("INSTRUMENTS") || set.endsWith("SETS")) {
                tools.add(set);
                tools.addAll(members);
            }
        }
        List<String> sorted = new ArrayList<>(tools);
        sorted.sort(null);
        return sorted;
    }

    /** Kinds of ammunition: AMMO items and the ammunition the weapons use (ARROW, BOLT...). */
    public static List<String> ammunition() {
        Set<String> ammo = new LinkedHashSet<>(Arrays.asList(ItemManager.getInstance().getAmmos()));
        for (String weapon : ItemManager.getInstance().getAllWeapons()) {
            String used = ItemManager.getInstance().getString(weapon, "ammo");
            if (!used.isEmpty()) {
                ammo.add(used);
            }
        }
        List<String> sorted = new ArrayList<>(ammo);
        sorted.sort(null);
        return sorted;
    }

    /** Everything that can go in an equipment list: items, packs, coins, sets... (also items with only a name). */
    public static List<String> equipment() {
        Set<String> ids = new LinkedHashSet<>(Arrays.asList(ItemManager.getInstance().getAllItems()));
        ids.addAll(Arrays.asList(groups().getStrings("sets")));
        ids.addAll(Arrays.asList(groups().getStrings("packages")));
        ids.addAll(money());
        for (String section : List.of("backgrounds", "classes")) { // items only mentioned in starting equipment
            for (String element : groups().getStrings(section)) {
                for (String entry : groups().getStrings(section, element, "equipment")) {
                    ids.add(com.dnd.utils.items.ItemEntry.parse(entry).name());
                }
            }
        }
        for (String language : CustomContentFiles.languages()) {
            for (String key : PropertiesLoader.load("translations", language, true).stringPropertyNames()) {
                if (key.startsWith("ITEM_")) {
                    ids.add(key);
                }
            }
        }
        return new ArrayList<>(ids);
    }

    /** The weapon category for "Martial weapons that have the Finesse or Light property" and similar. */
    public static String weaponCategory(String tag, List<String> properties) {
        JsonObject categories = groups().getObject("weapon categories");
        if (categories == null) {
            return null;
        }
        for (String id : categories.keySet()) {
            JsonObject category = categories.getAsJsonObject(id);
            List<String> attributes = new ArrayList<>();
            category.getAsJsonArray("attributes").forEach(element -> attributes.add(element.getAsString()));
            if (category.get("tag").getAsString().equals(tag) && new LinkedHashSet<>(attributes).equals(new LinkedHashSet<>(properties))) {
                return id;
            }
        }
        return null;
    }
}
