package com.dnd.content.parsing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.dnd.backend.GroupManager;
import com.dnd.content.ContentLists;
import com.dnd.content.CustomContent;
import com.google.gson.JsonObject;

/**
 * Reads an item copied from a web page: a row of the weapons or armor table, a tool, or an item
 * with its description (e.g. a magic item). Examples:
 * <pre>
 * Longsword	1d8 Slashing	Versatile (1d10)	Sap	3 lb.	15 GP
 * Longbow	1d8 Piercing	Ammunition (Range 150/600; Arrow), Heavy, Two-Handed	Slow	2 lb.	50 GP
 * Chain Mail	16	Str 13	Disadvantage	55 lb.	75 GP
 * Studded Leather Armor	12 + Dex modifier		55 lb.	45 GP      (also "13 + Dex modifier (max 2)")
 * Thieves' Tools (25 GP)   Ability: Dexterity   Weight: 1 lb.   Utilize: Pick a lock (DC 15)...
 * </pre>
 * The item type (weapon, armor...) is guessed from what the text contains.
 */
public final class ItemParser {
    private static final Pattern DAMAGE = Pattern.compile("(\\d+)d(\\d+)\\s+(Slashing|Piercing|Bludgeoning)", Pattern.CASE_INSENSITIVE);
    private static final Pattern VERSATILE = Pattern.compile("Versatile\\s*\\((\\d+)d(\\d+)\\)", Pattern.CASE_INSENSITIVE);
    private static final Pattern RANGE = Pattern.compile("Range\\s*(\\d+)\\s*/\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern AMMO = Pattern.compile("Ammunition\\s*\\([^;)]*;\\s*([^)]+)\\)", Pattern.CASE_INSENSITIVE);
    private static final Pattern COST = Pattern.compile("(\\d[\\d,]*)\\s*(CP|SP|EP|GP|PP)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern WEIGHT = Pattern.compile("(\\d+(?:[.,]\\d+)?|\\d+/\\d+)\\s*lbs?\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern DEX_AC = Pattern.compile("(\\d+)\\s*\\+\\s*Dex(?:terity)?(?:\\s*modifier)?(?:\\s*\\(max\\.?\\s*(\\d+)\\))?", Pattern.CASE_INSENSITIVE);
    private static final Pattern SHIELD_AC = Pattern.compile("(?:^|\\t|AC\\s*|Armor Class\\s*)\\+(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern STRENGTH = Pattern.compile("Str(?:ength)?\\s*(\\d+)", Pattern.CASE_INSENSITIVE);

    private ItemParser() {}

    public static Parsed parse(String input) {
        WebText text = new WebText(input);
        List<String> lines = text.lines();
        Parsed out = new Parsed();
        JsonObject data = out.data;
        String all = String.join("\n", lines);
        if (lines.isEmpty()) {
            return out;
        }

        // Name: the first cell of a table row, or the first line (without a "(25 GP)" price after it)
        String first = lines.get(0);
        out.name = (WebText.isTableRow(first) ? WebText.cells(first).get(0) : first)
            .replaceAll("\\s*\\(\\s*\\d[\\d,]*\\s*(CP|SP|EP|GP|PP)\\s*\\)\\s*$", "").strip();

        Matcher cost = COST.matcher(all);
        if (cost.find()) {
            data.addProperty("cost", Integer.parseInt(cost.group(1).replace(",", "")));
            data.addProperty("currency", Common.coin(cost.group(2)));
        } else {
            data.addProperty("cost", 0);
            data.addProperty("currency", "GOLD");
        }
        Matcher weight = WEIGHT.matcher(all);
        data.addProperty("weight", weight.find() ? number(weight.group(1)) : 0);

        // The stats, without the name: "Light Crossbow" doesn't have the Light property
        String stats = all.startsWith(out.name) ? all.substring(out.name.length()) : all;
        Matcher damage = DAMAGE.matcher(stats);
        Matcher dexAc = DEX_AC.matcher(stats);
        Matcher shieldAc = SHIELD_AC.matcher(stats);
        String ability = text.field("Ability");
        if (damage.find()) {
            weapon(stats, damage, data, out);
        } else if (dexAc.find()) {
            armor(stats, Integer.parseInt(dexAc.group(1)), dexAc.group(2) == null ? -1 : Integer.parseInt(dexAc.group(2)), data);
        } else if (shieldAc.find() || out.name.toLowerCase(Locale.ROOT).matches("(?s).*\\bshield\\b.*") && armorClassCell(first) > 0) {
            int ac = shieldAc.find(0) ? Integer.parseInt(shieldAc.group(1)) : armorClassCell(first);
            data.addProperty("type", "ARMOR");
            data.addProperty("armorClass", ac);
            data.add("tags", Common.array(List.of("SHIELDS")));
        } else if (armorClassCell(first) > 0 && (STRENGTH.matcher(stats).find() || stats.contains("Disadvantage") || all.matches("(?s).*\\b(Mail|Plate|Armor)\\b.*"))) {
            armor(stats, armorClassCell(first), 0, data);
        } else if (ability != null) {
            data.addProperty("type", "TOOL");
            List<String> abilities = Common.abilities(ability);
            data.addProperty("ability", abilities.isEmpty() ? "" : abilities.get(0));
            String craft = text.field("Craft");
            List<String> crafted = new ArrayList<>();
            if (craft != null) {
                for (String piece : WebText.splitList(craft)) {
                    crafted.add(Common.item(piece, out));
                }
            }
            data.add("craft", Common.array(crafted));
        } else {
            data.addProperty("type", "ITEM");
        }

        // Description: whatever isn't the name, a table row or a stat line
        StringBuilder description = new StringBuilder();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (WebText.isTableRow(line) || WebText.isSourceLine(line)
                    || WebText.labelValue(line, "Ability", "Weight", "Craft", "Cost") != null) {
                continue;
            }
            description.append(line.strip()).append('\n');
        }
        out.description = description.toString().strip();
        return out;
    }

    private static void weapon(String all, Matcher damage, JsonObject data, Parsed out) {
        data.addProperty("type", "WEAPON");
        data.addProperty("hits", Integer.parseInt(damage.group(1)));
        data.addProperty("damage", Integer.parseInt(damage.group(2)));
        data.add("attributes", Common.array(List.of(damage.group(3).toUpperCase(Locale.ROOT))));

        List<String> properties = new ArrayList<>();
        for (String property : GroupManager.getInstance().getStrings("weapon_properties")) {
            if (Pattern.compile("\\b" + property.replace("_", "[-\\s]?") + "\\b", Pattern.CASE_INSENSITIVE).matcher(all).find()) {
                properties.add(property);
            }
        }
        data.add("properties", Common.array(properties));

        Matcher versatile = VERSATILE.matcher(all);
        if (versatile.find()) {
            data.addProperty("versatileHits", Integer.parseInt(versatile.group(1)));
            data.addProperty("versatileDamage", Integer.parseInt(versatile.group(2)));
        }

        String mastery = "";
        for (String candidate : GroupManager.getInstance().getStrings("weapon_masteries")) {
            if (Pattern.compile("\\b" + candidate + "\\b", Pattern.CASE_INSENSITIVE).matcher(all).find()) {
                mastery = candidate;
            }
        }
        data.addProperty("mastery", mastery);

        Matcher range = RANGE.matcher(all);
        if (range.find()) {
            data.addProperty("shortRange", Integer.parseInt(range.group(1)));
            data.addProperty("longRange", Integer.parseInt(range.group(2)));
        }

        boolean ranged = properties.contains("AMMUNITION") || all.matches("(?is).*\\branged\\b.*");
        List<String> tags = new ArrayList<>();
        if (all.matches("(?is).*\\bmartial\\b.*")) {
            tags.add("MARTIAL_WEAPONS");
        } else if (all.matches("(?is).*\\bsimple\\b.*")) {
            tags.add("SIMPLE_WEAPONS");
        } else {
            out.note("Simple or Martial? Not in the text: choose it below");
        }
        tags.add(ranged ? "RANGED" : "MELEE");
        data.add("tags", Common.array(tags));

        Matcher ammo = AMMO.matcher(all);
        if (ammo.find()) {
            String name = ammo.group(1).strip();
            String id = NameLookup.find(name, ContentLists.ammunition());
            if (id == null) {
                id = CustomContent.normalize(name).replaceAll("S$", "");
                out.newNames.put(id, Common.capitalize(name));
            }
            data.addProperty("ammo", id);
        }
    }

    private static void armor(String all, int armorClass, int dexterity, JsonObject data) {
        data.addProperty("type", "ARMOR");
        data.addProperty("armorClass", armorClass);
        data.addProperty("dexterity", dexterity);
        Matcher strength = STRENGTH.matcher(all);
        data.addProperty("strength", strength.find() ? Integer.parseInt(strength.group(1)) : 0);
        data.addProperty("stealth", all.contains("Disadvantage"));
        String lower = all.toLowerCase(Locale.ROOT);
        String category;
        if (lower.contains("light armor")) {
            category = "LIGHT_ARMORS";
        } else if (lower.contains("medium armor")) {
            category = "MEDIUM_ARMORS";
        } else if (lower.contains("heavy armor")) {
            category = "HEAVY_ARMORS";
        } else {
            category = dexterity == -1 ? "LIGHT_ARMORS" : dexterity > 0 ? "MEDIUM_ARMORS" : "HEAVY_ARMORS";
        }
        data.add("tags", Common.array(List.of(category)));
    }

    /** The armor class in the second cell of an armor table row ("Chain Mail	16	Str 13..."), or 0. */
    private static int armorClassCell(String line) {
        List<String> cells = WebText.cells(line);
        if (cells.size() > 1 && cells.get(1).matches("\\+?\\d{1,2}")) {
            return Integer.parseInt(cells.get(1).replace("+", ""));
        }
        return 0;
    }

    private static double number(String text) {
        if (text.contains("/")) {
            String[] parts = text.split("/");
            return Double.parseDouble(parts[0]) / Double.parseDouble(parts[1]);
        }
        return Double.parseDouble(text.replace(',', '.'));
    }
}
