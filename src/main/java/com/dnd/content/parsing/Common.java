package com.dnd.content.parsing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.dnd.content.ContentLists;
import com.dnd.content.CustomContent;
import com.dnd.frontend.language.TranslationManager;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** Parsing steps shared by several element types. */
final class Common {
    private static final Pattern LEVEL_HEADING = Pattern.compile("^Level\\s+(\\d{1,2})\\s*[:.\\-]\\s*(.{1,80})$", Pattern.CASE_INSENSITIVE);
    private static final Pattern COINS = Pattern.compile("^(\\d[\\d,]*)\\s*(CP|SP|EP|GP|PP)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern QUANTITY = Pattern.compile("^(\\d+|a|an|one|two|three|four|five|six|seven|eight|nine|ten)\\s+(.+)$", Pattern.CASE_INSENSITIVE);

    private Common() {}

    /** "GP" -> GOLD, "sp" -> SILVER... */
    static String coin(String abbreviation) {
        return switch (abbreviation.toUpperCase(Locale.ROOT)) {
            case "CP" -> "COPPER";
            case "SP" -> "SILVER";
            case "EP" -> "ELECTRUM";
            case "PP" -> "PLATINUM";
            default -> "GOLD";
        };
    }

    /** The first line that can be a name: not a source line, not a label, not a table row. */
    static String name(WebText text) {
        for (String line : text.lines()) {
            if (WebText.isSourceLine(line) || WebText.isTableRow(line) || line.contains(":") || line.length() > 60) {
                continue;
            }
            return line.strip();
        }
        return "";
    }

    static JsonArray array(List<String> values) {
        JsonArray array = new JsonArray();
        values.forEach(array::add);
        return array;
    }

    static JsonArray intArray(int[] values) {
        JsonArray array = new JsonArray();
        for (int value : values) {
            array.add(value);
        }
        return array;
    }

    /** Ability names in the text ("Strength or Dexterity" -> STRENGTH, DEXTERITY), in the text's order. */
    static List<String> abilities(String text) {
        List<String> found = new ArrayList<>();
        if (text == null) {
            return found;
        }
        java.util.TreeMap<Integer, String> byPosition = new java.util.TreeMap<>();
        for (String ability : ContentLists.abilities()) {
            for (String name : List.of(ability, TranslationManager.getTranslation(ability))) {
                Matcher matcher = Pattern.compile("(?i)\\b" + Pattern.quote(name.replace('_', ' ')) + "\\b").matcher(text);
                if (matcher.find()) {
                    byPosition.putIfAbsent(matcher.start(), ability);
                }
            }
        }
        for (String ability : byPosition.values()) {
            if (!found.contains(ability)) {
                found.add(ability);
            }
        }
        return found;
    }

    /** Skills in "Arcana and History" / "Choose 2: Athletics, Insight, or Survival" (missing names go to the notes). */
    static List<String> skills(String text, Parsed out) {
        String list = text.contains(":") ? text.substring(text.indexOf(':') + 1) : text;
        list = list.replaceFirst("(?i)^\\s*choose\\s+\\w+\\s+(from\\s+)?", "");
        List<String> missing = new ArrayList<>();
        List<String> skills = NameLookup.findAll(WebText.splitList(list), ContentLists.skills(), missing);
        for (String name : missing) {
            out.note("Skill not recognized: " + name);
        }
        return skills;
    }

    /**
     * Equipment "Choose A or B: (A) Greataxe, 4 Handaxes, Explorer's Pack, and 15 GP; or (B) 75 GP".
     * Adds "equipment" (option A, e.g. ["ITEM_GREATAXE", "4 ITEM_HANDAXE", "15 GOLD"]) and "gold" (option B) to data.
     */
    static void equipment(String text, JsonObject data, Parsed out) {
        if (text == null) {
            return;
        }
        String optionA = text;
        String optionB = "";
        Matcher options = Pattern.compile("\\(A\\)(.*?)(?:[;,]?\\s*or\\s*)?\\(B\\)(.*)", Pattern.DOTALL).matcher(text);
        if (options.find()) {
            optionA = options.group(1);
            optionB = options.group(2);
        } else {
            optionA = optionA.replaceFirst("(?i)^choose\\s+a\\s+or\\s+b\\s*:", "");
        }

        List<String> entries = new ArrayList<>();
        for (String piece : WebText.splitList(optionA)) {
            String entry = equipmentEntry(piece, out);
            if (entry != null) {
                entries.add(entry);
            }
        }
        data.add("equipment", array(entries));

        Matcher gold = Pattern.compile("(\\d[\\d,]*)\\s*GP", Pattern.CASE_INSENSITIVE).matcher(optionB);
        if (gold.find()) {
            data.addProperty("gold", Integer.parseInt(gold.group(1).replace(",", "")));
        }
    }

    /** "4 Handaxes" -> "4 ITEM_HANDAXE", "15 GP" -> "15 GOLD". Unknown items get a new ID (and their name is kept). */
    static String equipmentEntry(String piece, Parsed out) {
        String text = piece.strip().replaceAll("[.]$", "")
            .replaceAll("(?i)\\s*\\((?:same as|see)[^)]*\\)", "").strip(); // "Gaming Set (same as above)"
        if (text.isEmpty()) {
            return null;
        }
        Matcher coins = COINS.matcher(text);
        if (coins.matches()) {
            return coins.group(1).replace(",", "") + " " + coin(coins.group(2));
        }
        int quantity = 1;
        Matcher withQuantity = QUANTITY.matcher(text);
        if (withQuantity.matches()) {
            quantity = WebText.count(withQuantity.group(1), 1);
            text = withQuantity.group(2).strip();
        }
        String id = find(text);
        if (id == null) {
            // "8 sheets of Parchment" -> "Parchment Sheets" or "Parchment"; "20 Arrows" -> "Arrow"
            Matcher of = Pattern.compile("(?i)^(\\w+) of (.+)$").matcher(text);
            if (of.matches()) {
                id = find(of.group(2) + " " + of.group(1));
                if (id == null) {
                    id = find(of.group(2));
                }
            }
        }
        String name = quantity > 1 ? singular(text) : text;
        if (id == null) {
            id = item(name, out);
        } else if (!TranslationManager.hasTranslation(id)) {
            out.newNames.putIfAbsent(id, capitalize(name)); // known ID, but without a name yet
        }
        return quantity == 1 ? id : quantity + " " + id;
    }

    private static String find(String name) {
        String id = NameLookup.find(name, ContentLists.equipment());
        return id != null ? id : NameLookup.find(name, ContentLists.tools());
    }

    /** "Arrows" -> "Arrow", "Bodies" -> "Body" (for new items: their ID and name are singular). */
    static String singular(String name) {
        if (name.matches("(?i).*[^aeiou]ies$")) {
            return name.substring(0, name.length() - 3) + "y";
        }
        if (name.matches("(?i).*[^s]s$")) {
            return name.substring(0, name.length() - 1);
        }
        return name;
    }

    /** The ID of an item, tool or pack named in the text; a new ID if it doesn't exist yet. */
    static String item(String name, Parsed out) {
        String id = find(name);
        if (id == null) {
            id = "ITEM_" + CustomContent.normalize(name);
            out.newNames.put(id, capitalize(name));
            out.note("New item (only its name will be saved): " + name);
        }
        return id;
    }

    /** A tool, set of tools ("Choose three Musical Instruments") or a choice between two sets. */
    static List<String> tools(String text, Parsed out) {
        List<String> tools = new ArrayList<>();
        if (text == null || text.isBlank() || text.strip().equalsIgnoreCase("none")) {
            return tools;
        }
        String clean = text.replaceAll("\\(.*?\\)", "").strip();
        int count = 1;
        Matcher choose = Pattern.compile("(?i)^choose\\s+(\\w+)\\s+(?:(?:type|kind)s?\\s+of\\s+)?(.+)$").matcher(clean);
        if (choose.matches()) {
            count = WebText.count(choose.group(1), 1);
            clean = choose.group(2).strip();
        }
        String id = NameLookup.find(clean, ContentLists.tools());
        if (id == null && clean.toLowerCase(Locale.ROOT).contains(" or ")) {
            // "Artisan's Tools or Musical Instrument" -> ARTISAN_TOOLS_MUSICAL_INSTRUMENTS, if that set exists
            List<String> parts = new ArrayList<>();
            for (String part : clean.split("(?i)\\s+or\\s+")) {
                String partId = NameLookup.find(part, ContentLists.tools());
                parts.add(partId == null ? "?" : partId);
            }
            String combined = String.join("_", parts);
            if (ContentLists.tools().contains(combined)) {
                id = combined;
            }
        }
        if (id == null) {
            for (String part : WebText.splitList(clean)) {
                tools.add(item(part, out));
            }
            return tools;
        }
        for (int i = 0; i < count; i++) {
            tools.add(id);
        }
        return tools;
    }

    /** Weapon proficiencies: "Simple and Martial weapons", "Simple weapons and Martial weapons that have the Light property". */
    static List<String> weapons(String text) {
        List<String> weapons = new ArrayList<>();
        if (text == null) {
            return weapons;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("simple")) {
            weapons.add("SIMPLE_WEAPONS");
        }
        if (lower.contains("martial")) {
            Matcher property = Pattern.compile("martial weapons? that ha(?:ve|s) the (.+?) propert").matcher(lower);
            if (property.find()) {
                List<String> properties = new ArrayList<>();
                for (String name : WebText.splitList(property.group(1))) {
                    properties.add(CustomContent.normalize(name));
                }
                String category = ContentLists.weaponCategory("MARTIAL_WEAPONS", properties);
                weapons.add(category != null ? category : "MARTIAL_WEAPONS");
            } else {
                weapons.add("MARTIAL_WEAPONS");
            }
        }
        return weapons;
    }

    /** Armor training: "Light and Medium armor and Shields" -> LIGHT_ARMORS, MEDIUM_ARMORS, SHIELDS. */
    static List<String> armors(String text) {
        List<String> armors = new ArrayList<>();
        if (text == null) {
            return armors;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.matches(".*\\blight\\b.*") && lower.contains("armor")) {
            armors.add("LIGHT_ARMORS");
        }
        if (lower.contains("medium")) {
            armors.add("MEDIUM_ARMORS");
        }
        if (lower.contains("heavy")) {
            armors.add("HEAVY_ARMORS");
        }
        if (lower.contains("shield")) {
            armors.add("SHIELDS");
        }
        return armors;
    }

    /** "Level 3: Frenzy" -> {3, "Frenzy"}, or null. */
    static Object[] levelHeading(String line) {
        if (WebText.isTableRow(line)) {
            return null;
        }
        Matcher matcher = LEVEL_HEADING.matcher(line.strip());
        if (!matcher.matches() || matcher.group(2).strip().endsWith(".")) {
            return null;
        }
        return new Object[] {Integer.parseInt(matcher.group(1)), matcher.group(2).strip()};
    }

    /**
     * Features written as headings ("Level 1: Rage") followed by their text, from line start onwards.
     * Table rows inside a feature are kept, with " | " between the cells.
     */
    static List<Parsed.Trait> levelFeatures(List<String> lines, int start) {
        List<Parsed.Trait> traits = new ArrayList<>();
        int level = -1;
        String name = null;
        StringBuilder text = new StringBuilder();
        for (int i = start; i < lines.size(); i++) {
            Object[] heading = levelHeading(lines.get(i));
            if (heading != null) {
                if (name != null) {
                    traits.add(new Parsed.Trait(level, name, text.toString().strip()));
                }
                level = (Integer) heading[0];
                name = (String) heading[1];
                text.setLength(0);
            } else if (name != null) {
                text.append(lines.get(i).strip().replace("\t", " | ")).append('\n');
            }
        }
        if (name != null) {
            traits.add(new Parsed.Trait(level, name, text.toString().strip()));
        }
        return traits;
    }

    /**
     * Features written as paragraphs with a title ("Darkvision. You have..."), from start to end (exclusive).
     * Paragraphs without a title continue the previous feature. Titles in skip are left out.
     * Lines before the first title are returned in intro (if not null).
     */
    static List<Parsed.Trait> titledFeatures(List<String> lines, int start, int end, Set<String> skip, StringBuilder intro) {
        List<Parsed.Trait> traits = new ArrayList<>();
        String name = null;
        StringBuilder text = new StringBuilder();
        for (int i = start; i < end; i++) {
            String line = lines.get(i);
            String[] titled = WebText.titledParagraph(line);
            if (titled != null) {
                if (name != null) {
                    traits.add(new Parsed.Trait(0, name, text.toString().strip()));
                }
                name = titled[0];
                text.setLength(0);
                text.append(titled[1]).append('\n');
            } else if (name != null) {
                text.append(line.strip().replace("\t", " | ")).append('\n');
            } else if (intro != null) {
                intro.append(line.strip()).append('\n');
            }
        }
        if (name != null) {
            traits.add(new Parsed.Trait(0, name, text.toString().strip()));
        }
        traits.removeIf(trait -> skip.stream().anyMatch(title -> title.equalsIgnoreCase(trait.name())));
        return traits;
    }

    static String capitalize(String text) {
        String strip = text.strip();
        return strip.isEmpty() ? strip : Character.toUpperCase(strip.charAt(0)) + strip.substring(1);
    }
}
