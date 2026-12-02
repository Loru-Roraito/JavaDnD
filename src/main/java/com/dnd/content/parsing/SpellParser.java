package com.dnd.content.parsing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.dnd.content.ContentLists;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * Reads a spell copied from a web page. Understands both wikidot layouts:
 * <pre>
 * Fireball                                   Fireball
 * Level 3 Evocation (Sorcerer, Wizard)       3rd-level evocation
 * Casting Time: Action                       Casting Time: 1 action
 * Range: 150 feet                            Range: 150 feet
 * Components: V, S, M (a ball of ...)        Components: V, S, M (a tiny ball of ...)
 * Duration: Instantaneous                    Duration: Instantaneous
 * A bright streak flashes...                 A bright streak flashes...
 *                                            Spell Lists. Sorcerer, Wizard
 * </pre>
 * Ranges are stored in feet: -1 is Self, 0 is Touch, -2 anything else (Sight, Unlimited, Special).
 */
public final class SpellParser {
    private static final Pattern LEVEL_2024 = Pattern.compile("^Level\\s+(\\d)\\s+([A-Za-z]+)(?:\\s*\\(([^)]*)\\))?", Pattern.CASE_INSENSITIVE);
    private static final Pattern CANTRIP = Pattern.compile("^([A-Za-z]+)\\s+Cantrip(?:\\s*\\(([^)]*)\\))?", Pattern.CASE_INSENSITIVE);
    private static final Pattern LEVEL_2014 = Pattern.compile("^(\\d)(?:st|nd|rd|th)[- ]level\\s+([A-Za-z]+)(\\s*\\(ritual\\))?", Pattern.CASE_INSENSITIVE);
    private static final String[] LABELS = {"Casting Time", "Range", "Components", "Duration", "Spell Lists", "Classes"};

    private SpellParser() {}

    public static Parsed parse(String input) {
        WebText text = new WebText(input);
        List<String> lines = text.lines();
        Parsed out = new Parsed();
        JsonObject data = out.data;
        data.addProperty("level", 0);
        data.addProperty("ritual", false);
        data.addProperty("concentration", false);
        List<String> lists = new ArrayList<>();

        int levelLine = -1;
        for (int i = 0; i < lines.size() && levelLine < 0; i++) {
            String line = lines.get(i).strip();
            Matcher matcher = LEVEL_2024.matcher(line);
            if (matcher.find()) {
                data.addProperty("level", Integer.parseInt(matcher.group(1)));
                school(matcher.group(2), data, out);
                lists.addAll(listNames(matcher.group(3)));
                levelLine = i;
                continue;
            }
            matcher = CANTRIP.matcher(line);
            if (matcher.find() && matcher.start() == 0 && line.length() < 80) {
                school(matcher.group(1), data, out);
                lists.addAll(listNames(matcher.group(2)));
                levelLine = i;
                continue;
            }
            matcher = LEVEL_2014.matcher(line);
            if (matcher.find()) {
                data.addProperty("level", Integer.parseInt(matcher.group(1)));
                school(matcher.group(2), data, out);
                if (matcher.group(3) != null) {
                    data.addProperty("ritual", true);
                }
                levelLine = i;
            }
        }
        if (levelLine < 0) {
            out.note("Level and school not found (expected a line like \"Level 3 Evocation (Wizard)\")");
        }
        for (int i = 0; i < Math.max(levelLine, 0); i++) {
            if (!WebText.isSourceLine(lines.get(i))) {
                out.name = lines.get(i).strip();
                break;
            }
        }
        if (out.name.isEmpty() && levelLine < 0) {
            out.name = Common.name(text);
        }

        castingTime(text.field("Casting Time"), data, out);
        range(text.field("Range"), data, out);
        components(text.field("Components"), data, out);
        duration(text.field("Duration"), data, out);

        String listLine = text.field("Spell Lists", "Classes");
        if (listLine != null) {
            lists.addAll(listNames(listLine));
        }
        List<String> missing = new ArrayList<>();
        List<String> classes = NameLookup.findAll(lists, ContentLists.classes(), missing);
        missing.forEach(name -> out.note("Class not recognized: " + name));
        data.add("lists", Common.array(classes));

        // The description: everything after the last stat line
        int start = levelLine + 1;
        for (int i = 0; i < lines.size(); i++) {
            for (String label : new String[] {"Casting Time", "Range", "Components", "Duration"}) {
                if (WebText.labelValue(lines.get(i), label) != null) {
                    start = Math.max(start, i + 1);
                }
            }
        }
        StringBuilder description = new StringBuilder();
        for (int i = start; i < lines.size(); i++) {
            String line = lines.get(i);
            if (WebText.labelValue(line, LABELS) != null || WebText.isSourceLine(line)) {
                continue;
            }
            description.append(line.strip().replace("\t", " | ")).append('\n');
        }
        out.description = description.toString().strip();
        return out;
    }

    private static List<String> listNames(String text) {
        List<String> names = new ArrayList<>();
        if (text != null) {
            for (String name : WebText.splitList(text)) {
                names.add(name.replaceAll("(?i)\\s*\\(.*\\)$", "").strip());
            }
        }
        return names;
    }

    private static void school(String name, JsonObject data, Parsed out) {
        String school = NameLookup.find(name, ContentLists.SCHOOLS);
        if (school == null) {
            out.note("School not recognized: " + name);
            school = "";
        }
        data.addProperty("school", school);
    }

    private static void castingTime(String text, JsonObject data, Parsed out) {
        data.addProperty("time", 1);
        data.addProperty("timeSpan", "ACTION");
        if (text == null) {
            out.note("Casting time not found");
            return;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("ritual")) {
            data.addProperty("ritual", true);
        }
        data.addProperty("time", WebText.firstNumber(lower, 1));
        String span;
        if (lower.contains("bonus action")) {
            span = "BONUS_ACTION";
        } else if (lower.startsWith("reaction") || lower.matches("^\\d*\\s*reaction.*")) {
            span = "REACTION";
        } else if (lower.matches(".*\\bminutes?\\b.*")) {
            span = "MINUTE";
        } else if (lower.matches(".*\\bhours?\\b.*")) {
            span = "HOUR";
        } else {
            span = "ACTION";
        }
        data.addProperty("timeSpan", span);
    }

    private static void range(String text, JsonObject data, Parsed out) {
        int range = -2;
        if (text == null) {
            out.note("Range not found");
        } else {
            String lower = text.toLowerCase(Locale.ROOT);
            Matcher feet = Pattern.compile("(\\d[\\d,]*)\\s*(?:feet|foot|ft)").matcher(lower);
            Matcher miles = Pattern.compile("(\\d[\\d,]*)\\s*miles?").matcher(lower);
            if (lower.startsWith("self")) {
                range = -1;
            } else if (lower.startsWith("touch")) {
                range = 0;
            } else if (feet.find()) {
                range = Integer.parseInt(feet.group(1).replace(",", ""));
            } else if (miles.find()) {
                range = Integer.parseInt(miles.group(1).replace(",", "")) * 5280;
            } else {
                out.note("Range \"" + text + "\" saved as Special");
            }
        }
        data.addProperty("range", range);
    }

    private static void components(String text, JsonObject data, Parsed out) {
        boolean verbal = false;
        boolean somatic = false;
        boolean material = false;
        if (text == null) {
            out.note("Components not found");
        } else {
            String outside = text.replaceAll("\\(.*\\)", "");
            verbal = outside.matches("(?i).*\\bV\\b.*");
            somatic = outside.matches("(?i).*\\bS\\b.*");
            material = outside.matches("(?i).*\\bM\\b.*");
            Matcher materials = Pattern.compile("\\((.*)\\)").matcher(text);
            if (material && materials.find()) {
                out.material = materials.group(1).strip();
            }
        }
        JsonArray components = new JsonArray();
        components.add(verbal);
        components.add(somatic);
        components.add(material);
        data.add("components", components);
    }

    private static void duration(String text, JsonObject data, Parsed out) {
        data.addProperty("duration", 0);
        data.addProperty("durationSpan", "INSTANTANEOUS");
        if (text == null) {
            out.note("Duration not found");
            return;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("concentration")) {
            data.addProperty("concentration", true);
        }
        Matcher amount = Pattern.compile("(\\d+)\\s*(round|minute|hour|day)s?").matcher(lower);
        if (amount.find()) {
            data.addProperty("duration", Integer.parseInt(amount.group(1)));
            data.addProperty("durationSpan", amount.group(2).toUpperCase(Locale.ROOT));
        } else if (lower.contains("dispelled")) {
            data.addProperty("durationSpan", "DISPELLED");
        } else if (!lower.contains("instantaneous")) {
            data.addProperty("durationSpan", "SPECIAL");
        }
    }
}
