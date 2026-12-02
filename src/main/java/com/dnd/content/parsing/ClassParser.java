package com.dnd.content.parsing;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.dnd.content.ContentLists;
import com.google.gson.JsonObject;

/**
 * Reads a class (or a subclass) copied from a web page (wikidot 2024 layout):
 * <pre>
 * Barbarian
 * Primary Ability	Strength                               (the "Core Barbarian Traits" table)
 * Hit Point Die	D12 per Barbarian level
 * Saving Throw Proficiencies	Strength and Constitution
 * Skill Proficiencies	Choose 2: Animal Handling, Athletics, ...
 * Weapon Proficiencies	Simple and Martial weapons
 * Armor Training	Light and Medium armor and Shields
 * Starting Equipment	Choose A or B: (A) Greataxe, 4 Handaxes, Explorer's Pack, and 15 GP; or (B) 75 GP
 * As a Multiclass Character: ... proficiency with Martial weapons, and training with Shields.
 * Level	Proficiency Bonus	Class Features	Rages	Rage Damage	Weapon Mastery     (the features table)
 * 1	+2	Rage, Unarmored Defense, Weapon Mastery	2	+2	2
 * ...
 * Level 1: Rage                                            (one heading per feature, then its text)
 * You can imbue yourself with a primal power called Rage...
 * </pre>
 * Features that the app handles by itself (Spellcasting, Weapon Mastery, Ability Score Improvement,
 * Fighting Style, Epic Boon, the subclass choice) become data instead of features.
 */
public final class ClassParser {
    private static final Pattern HIT_DIE = Pattern.compile("[dD](\\d+)");

    private ClassParser() {}

    public static Parsed parseClass(String input) {
        return parse(input, false);
    }

    public static Parsed parseSubclass(String input) {
        return parse(input, true);
    }

    private static Parsed parse(String input, boolean subclass) {
        WebText text = new WebText(input);
        List<String> lines = text.lines();
        Parsed out = new Parsed();
        JsonObject data = out.data;
        out.name = Common.name(text);

        if (!subclass) {
            coreTraits(text, data, out);
            multiclass(lines, data, out);
        }
        Table table = Table.find(lines);
        List<Parsed.Trait> features = Common.levelFeatures(lines, 0);
        if (table != null) {
            tableData(table, data, out);
        }
        handleSpecialFeatures(features, table, data, out, subclass);

        // Description: what comes before the stats, the table and the features
        StringBuilder description = new StringBuilder();
        for (String line : lines) {
            if (WebText.isTableRow(line) || Common.levelHeading(line) != null || line.toLowerCase(Locale.ROOT).contains("multiclass")
                    || line.matches("(?i)^(core .* traits|.* features)$")) {
                break;
            }
            if (!line.strip().equals(out.name) && !WebText.isSourceLine(line) && !line.contains(":")) {
                description.append(line.strip()).append('\n');
            }
        }
        out.description = description.toString().strip();
        return out;
    }

    private static void coreTraits(WebText text, JsonObject data, Parsed out) {
        String primary = text.field("Primary Ability");
        List<String> primaryAbilities = Common.abilities(primary);
        data.add("primary_ability", Common.array(primaryAbilities));
        if (primaryAbilities.size() > 1) {
            data.addProperty("both_abilities", primary.toLowerCase(Locale.ROOT).contains(" and "));
        }
        if (primary == null) {
            out.note("Primary Ability not found");
        }

        String hitDie = text.field("Hit Point Die", "Hit Dice", "Hit Die");
        Matcher die = HIT_DIE.matcher(hitDie == null ? "" : hitDie);
        data.addProperty("hit_die", die.find() ? Integer.parseInt(die.group(1)) : 8);
        if (hitDie == null) {
            out.note("Hit Point Die not found: d8 used");
        }

        String saves = text.field("Saving Throw Proficiencies", "Saving Throws");
        data.add("abilities", Common.array(Common.abilities(saves)));

        String skills = text.field("Skill Proficiencies", "Skills");
        if (skills != null) {
            Matcher choose = Pattern.compile("(?i)choose\\s+(?:any\\s+)?(\\w+)").matcher(skills);
            data.addProperty("skills_number", choose.find() ? WebText.count(choose.group(1), 2) : 2);
            boolean any = skills.toLowerCase(Locale.ROOT).matches(".*choose\\s+any\\b.*");
            data.add("skills", Common.array(any ? ContentLists.skills() : Common.skills(skills, out)));
        } else {
            out.note("Skill Proficiencies not found");
        }

        data.add("weapons", Common.array(Common.weapons(text.field("Weapon Proficiencies", "Weapons"))));
        data.add("armors", Common.array(Common.armors(text.field("Armor Training", "Armor"))));
        List<String> tools = Common.tools(text.field("Tool Proficiencies", "Tool Proficiency", "Tools"), out);
        if (!tools.isEmpty()) {
            data.add("tools", Common.array(tools));
        }

        String equipment = text.field("Starting Equipment");
        data.addProperty("gold", 0);
        if (equipment != null) {
            Common.equipment(equipment, data, out);
        } else {
            out.note("Starting Equipment not found");
        }
    }

    /** "As a Multiclass Character: ... proficiency with Martial weapons, and training with Shields." */
    private static void multiclass(List<String> lines, JsonObject data, Parsed out) {
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (!line.toLowerCase(Locale.ROOT).contains("multiclass")) {
                continue;
            }
            String content = line;
            if (content.strip().length() < 40 && i + 1 < lines.size()) { // the text is on the next line
                content = content + " " + lines.get(i + 1);
            }
            String lower = content.toLowerCase(Locale.ROOT);
            if (!lower.contains("gain") && !lower.contains("proficien") && !lower.contains("training")) {
                continue;
            }
            data.add("extra_weapons", Common.array(Common.weapons(after(content, "weapon"))));
            data.add("extra_armors", Common.array(Common.armors(after(content, "training"))));
            Matcher skill = Pattern.compile("(?i)(\\w+) skills? of your choice").matcher(content);
            if (skill.find()) {
                data.addProperty("more_skills", WebText.count(skill.group(1), 1));
            }
            Matcher tool = Pattern.compile("(?i)proficiency with (?:one )?([^,.]*?(?:Tools|Kit|Supplies|Instrument)s?)").matcher(content);
            if (tool.find()) {
                data.add("extra_tools", Common.array(Common.tools(tool.group(1), out)));
            }
            return;
        }
    }

    /** The part of the sentence about weapons / armor, so "Light" in "Light armor" isn't read as a weapon property. */
    private static String after(String text, String word) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (word.equals("weapon")) {
            Matcher weapons = Pattern.compile("(simple|martial)[^,;.]*weapons?[^,;.]*").matcher(lower);
            StringBuilder found = new StringBuilder();
            while (weapons.find()) {
                found.append(weapons.group()).append(' ');
            }
            return found.toString();
        }
        int index = lower.indexOf("training");
        return index < 0 ? "" : lower.substring(index);
    }

    /** Numbers per level from the features table: cantrips, prepared spells, spell slots, weapon masteries. */
    private static void tableData(Table table, JsonObject data, Parsed out) {
        Map<String, int[]> columns = new LinkedHashMap<>();
        List<String> unused = new ArrayList<>();
        for (int column = 0; column < table.header.size(); column++) {
            String name = table.header.get(column).toLowerCase(Locale.ROOT);
            if (name.equals("level") || name.contains("proficiency") || name.contains("features") || name.isEmpty()
                    || name.startsWith("spell slots per")) {
                continue;
            }
            int[] values = table.numbers(column);
            if (name.contains("cantrip")) {
                columns.put("cantrips", values);
            } else if (name.contains("prepared") || name.contains("spells known")) {
                columns.put("prepared", values);
            } else if (name.contains("mastery") || name.contains("masteries")) {
                columns.put("masteries", values);
            } else if (name.equals("spell slots")) {
                columns.put("pact_slots", values);
            } else if (name.equals("slot level")) {
                columns.put("pact_level", values);
            } else {
                unused.add(table.header.get(column));
            }
        }
        for (String key : List.of("cantrips", "prepared", "masteries")) {
            if (columns.containsKey(key)) {
                data.add(key, Common.intArray(columns.get(key)));
            }
        }
        if (!unused.isEmpty()) {
            out.note("Table columns not used (set them in Features if needed): " + String.join(", ", unused));
        }

        // Spell slots: 9 columns = full caster, 5 = half caster, 4 = third caster
        int slotColumns = table.slotColumns;
        if (slotColumns > 0) {
            data.addProperty("spell_levels", slotColumns >= 9 ? 1 : slotColumns >= 5 ? 2 : 3);
        } else if (columns.containsKey("pact_slots") && columns.containsKey("pact_level")) {
            // Pact Magic: a few slots, all of one level
            JsonObject slots = new JsonObject();
            int[] counts = columns.get("pact_slots");
            int[] levels = columns.get("pact_level");
            slots.add("0", Common.intArray(new int[9]));
            for (int level = 1; level <= 20; level++) {
                int[] row = new int[9];
                int slotLevel = levels[level - 1];
                if (slotLevel >= 1 && slotLevel <= 9) {
                    row[slotLevel - 1] = counts[level - 1];
                }
                slots.add(String.valueOf(level), Common.intArray(row));
            }
            data.add("spell_slots", slots);
        }
    }

    /** Spellcasting, Ability Score Improvements, Fighting Styles... become data; the rest are the class's features. */
    private static void handleSpecialFeatures(List<Parsed.Trait> features, Table table, JsonObject data, Parsed out, boolean subclass) {
        TreeSet<Integer> featLevels = new TreeSet<>();
        TreeSet<Integer> fightingStyleLevels = new TreeSet<>();
        if (table != null) {
            for (int level = 1; level <= 20; level++) {
                for (String name : table.features(level)) {
                    String lower = name.toLowerCase(Locale.ROOT);
                    if (lower.contains("ability score improvement") || lower.equals("epic boon")) {
                        featLevels.add(level);
                    } else if (lower.contains("fighting style")) {
                        fightingStyleLevels.add(level);
                    }
                }
            }
        }
        for (Parsed.Trait feature : features) {
            String lower = feature.name().toLowerCase(Locale.ROOT);
            if (lower.contains("ability score improvement") || lower.equals("epic boon")) {
                featLevels.add(feature.level());
            } else if (lower.contains("fighting style")) {
                fightingStyleLevels.add(feature.level());
            } else if (lower.equals("spellcasting") || lower.equals("pact magic")) {
                spellcasting(feature.text(), data, out);
            } else if (lower.equals("weapon mastery") || lower.endsWith(" subclass") || lower.equals("subclass feature")) {
                // handled by the app (masteries come from the table, subclasses from the Subclasses section)
            } else {
                int level = feature.level() > 0 ? feature.level() : table != null ? table.levelOf(feature.name()) : 1;
                out.traits.add(new Parsed.Trait(level, feature.name(), feature.text()));
            }
        }
        if (!featLevels.isEmpty() && !subclass) {
            data.add("feats", Common.intArray(featLevels.stream().mapToInt(Integer::intValue).toArray()));
        }
        if (!fightingStyleLevels.isEmpty()) {
            data.add("fighting_styles", Common.intArray(fightingStyleLevels.stream().mapToInt(Integer::intValue).toArray()));
        }
        if (features.isEmpty()) {
            out.note("No features found (expected headings like \"Level 1: Rage\")");
        }
    }

    /** "Charisma is your spellcasting ability", and when prepared spells can be changed. */
    private static void spellcasting(String text, JsonObject data, Parsed out) {
        Matcher ability = Pattern.compile("(?i)(\\w+) is your spellcasting ability").matcher(text);
        if (ability.find()) {
            List<String> abilities = Common.abilities(ability.group(1));
            if (!abilities.isEmpty()) {
                data.addProperty("spellcasting", abilities.get(0));
            }
        } else {
            out.note("Spellcasting ability not found");
        }
        String changing = text;
        for (String paragraph : text.split("\n")) {
            if (paragraph.toLowerCase(Locale.ROOT).startsWith("changing")) {
                changing = paragraph;
            }
        }
        String lower = changing.toLowerCase(Locale.ROOT);
        data.addProperty("change", lower.contains("long rest") ? "LONG_REST" : "LEVEL_UP");
        data.addProperty("limited", lower.contains("replace one") || lower.contains("one spell") || lower.contains("one of"));
    }

    /** The features table: one row per level. */
    private static final class Table {
        List<String> header = new ArrayList<>();
        final List<List<String>> rows = new ArrayList<>(); // rows.get(0) is the first level of the table
        int firstLevel;
        int slotColumns; // "Spell Slots per Spell Level" columns, at the end of the rows
        int featuresColumn = -1;

        /** The first run of table rows whose first cells are consecutive levels. */
        static Table find(List<String> lines) {
            for (int i = 0; i + 1 < lines.size(); i++) {
                if (!WebText.isTableRow(lines.get(i)) || !isLevelCell(WebText.cells(lines.get(i)).get(0))) {
                    continue;
                }
                int level = WebText.cellNumber(WebText.cells(lines.get(i)).get(0));
                Table table = new Table();
                table.firstLevel = level;
                int j = i;
                while (j < lines.size() && WebText.isTableRow(lines.get(j))
                        && isLevelCell(WebText.cells(lines.get(j)).get(0))
                        && WebText.cellNumber(WebText.cells(lines.get(j)).get(0)) == level + (j - i)) {
                    table.rows.add(WebText.cells(lines.get(j)));
                    j++;
                }
                if (table.rows.size() < 2) {
                    continue;
                }
                table.readHeader(lines, i);
                return table;
            }
            return null;
        }

        private static boolean isLevelCell(String cell) {
            return cell.matches("(?i)\\d{1,2}(st|nd|rd|th)?");
        }

        /** The header lines above the rows: names, and maybe a line of slot levels (1 2 3 ... 9). */
        private void readHeader(List<String> lines, int firstRow) {
            int width = rows.get(0).size();
            int index = firstRow - 1;
            List<String> slotHeader = null;
            if (index >= 0 && WebText.isTableRow(lines.get(index)) && WebText.cells(lines.get(index)).stream().allMatch(c -> c.matches("(?i)\\d(st|nd|rd|th)?"))) {
                slotHeader = WebText.cells(lines.get(index));
                index--;
            }
            if (index >= 0 && (WebText.isTableRow(lines.get(index)) || lines.get(index).toLowerCase(Locale.ROOT).contains("level"))) {
                header = new ArrayList<>(WebText.cells(lines.get(index)));
            }
            if (slotHeader != null) {
                slotColumns = slotHeader.size();
            } else if (!header.isEmpty() && header.get(header.size() - 1).toLowerCase(Locale.ROOT).startsWith("spell slots per")) {
                slotColumns = width - (header.size() - 1);
            }
            for (int i = 0; i < header.size(); i++) {
                if (header.get(i).toLowerCase(Locale.ROOT).contains("features")) {
                    featuresColumn = i;
                }
            }
            if (featuresColumn < 0 && width > 2) {
                featuresColumn = 2; // Level, Proficiency Bonus, Class Features
            }
        }

        /** A column as numbers for levels 1-20 ("—" is 0, levels the table doesn't have are 0). */
        int[] numbers(int column) {
            int[] values = new int[20];
            for (int i = 0; i < rows.size(); i++) {
                int level = firstLevel + i;
                if (level >= 1 && level <= 20 && column < rows.get(i).size()) {
                    values[level - 1] = WebText.cellNumber(rows.get(i).get(column));
                }
            }
            return values;
        }

        List<String> features(int level) {
            int i = level - firstLevel;
            if (featuresColumn < 0 || i < 0 || i >= rows.size() || featuresColumn >= rows.get(i).size()) {
                return List.of();
            }
            return WebText.splitList(rows.get(i).get(featuresColumn));
        }

        /** The first level whose features include the name (1 if none). */
        int levelOf(String name) {
            for (int level = 1; level <= 20; level++) {
                for (String feature : features(level)) {
                    if (feature.equalsIgnoreCase(name)) {
                        return level;
                    }
                }
            }
            return 1;
        }
    }
}
