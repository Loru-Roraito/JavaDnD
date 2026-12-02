package com.dnd.content.parsing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.dnd.content.ContentLists;
import com.google.gson.JsonObject;

/**
 * Reads a feat copied from a web page:
 * <pre>
 * Grappler
 * General Feat (Prerequisite: Level 4+, Strength or Dexterity 13+)
 * You gain the following benefits.
 * Ability Score Increase. Increase your Strength or Dexterity score by 1, to a maximum of 20.
 * Punch and Grab. When you hit a creature...        (a feature of the feat)
 * Repeatable. You can take this feat more than once.
 * </pre>
 * The data's "type" is ORIGIN, GENERAL, EPIC_BOON, FIGHTING_STYLE or "" (only given by backgrounds).
 */
public final class FeatParser {
    private static final Pattern CATEGORY = Pattern.compile("^(Origin|General|Fighting Style|Epic Boon)\\s+Feat\\b\\s*(?:\\((.*)\\))?", Pattern.CASE_INSENSITIVE);
    private static final Pattern STAT = Pattern.compile("((?:[A-Z][a-z]+(?:,\\s*(?:or\\s+)?|\\s+or\\s+|\\s+and\\s+)?)+)\\s+(\\d+)\\+");

    private FeatParser() {}

    public static Parsed parse(String input) {
        WebText text = new WebText(input);
        List<String> lines = text.lines();
        Parsed out = new Parsed();
        JsonObject data = out.data;

        String type = "";
        String prerequisite = "";
        int categoryLine = -1;
        for (int i = 0; i < lines.size(); i++) {
            Matcher matcher = CATEGORY.matcher(lines.get(i).strip());
            if (matcher.find()) {
                type = matcher.group(1).toUpperCase(Locale.ROOT).replace(' ', '_');
                prerequisite = matcher.group(2) == null ? "" : matcher.group(2);
                categoryLine = i;
                break;
            }
        }
        String prerequisiteLine = text.field("Prerequisite", "Prerequisites");
        if (prerequisiteLine != null) {
            prerequisite = prerequisite + " " + prerequisiteLine;
        }
        if (categoryLine < 0) {
            out.note("Feat category not found (expected a line like \"General Feat (Prerequisite: Level 4+)\")");
        }
        for (int i = 0; i < lines.size(); i++) {
            if (i != categoryLine && !WebText.isSourceLine(lines.get(i))) {
                out.name = lines.get(i).strip();
                break;
            }
        }
        data.addProperty("type", type);

        int start = Math.max(categoryLine, lines.indexOf(out.name)) + 1;
        List<String> body = new ArrayList<>();
        for (int i = start; i < lines.size(); i++) {
            String line = lines.get(i);
            if (!WebText.isSourceLine(line) && WebText.labelValue(line, "Prerequisite", "Prerequisites") == null) {
                body.add(line);
            }
        }

        if (type.equals("FIGHTING_STYLE")) { // a fighting style is a single feature
            data.add("classes", Common.array(List.of()));
            out.description = String.join("\n", body).strip();
            return out;
        }

        // Prerequisites: level and minimum scores
        Matcher level = Pattern.compile("(?i)Level\\s+(\\d+)\\+").matcher(prerequisite);
        int defaultLevel = switch (type) {
            case "GENERAL" -> 4;
            case "EPIC_BOON" -> 19;
            default -> 0;
        };
        data.addProperty("level", level.find() ? Integer.parseInt(level.group(1)) : defaultLevel);
        int[] stats = new int[ContentLists.abilities().size()];
        Matcher stat = STAT.matcher(prerequisite);
        while (stat.find()) {
            for (String ability : Common.abilities(stat.group(1))) {
                stats[ContentLists.abilities().indexOf(ability)] = Integer.parseInt(stat.group(2));
            }
        }
        data.add("stats", Common.intArray(stats));
        String lowerPrerequisite = prerequisite.toLowerCase(Locale.ROOT);
        if (lowerPrerequisite.contains("spellcasting") || lowerPrerequisite.contains("pact magic")) {
            data.addProperty("magic", true);
        }

        // Benefits
        StringBuilder intro = new StringBuilder();
        List<Parsed.Trait> benefits = Common.titledFeatures(body, 0, body.size(), Set.of(), intro);
        boolean repeatable = false;
        List<String> abilities = new ArrayList<>();
        int max = 0;
        List<Parsed.Trait> traits = new ArrayList<>();
        for (Parsed.Trait benefit : benefits) {
            String name = benefit.name().toLowerCase(Locale.ROOT);
            if (name.equals("repeatable")) {
                repeatable = true;
            } else if (name.equals("ability score increase") || name.equals("ability score improvement")) {
                String lower = benefit.text().toLowerCase(Locale.ROOT);
                abilities = lower.contains("of your choice") ? ContentLists.abilities() : Common.abilities(benefit.text());
                Matcher by = Pattern.compile("by (\\d)").matcher(lower);
                max = by.find() ? Integer.parseInt(by.group(1)) : 1;
            } else {
                traits.add(benefit);
            }
        }
        String bodyText = String.join("\n", body).strip();
        String untitled = benefits.isEmpty() ? bodyText : intro.toString();
        if (abilities.isEmpty() && untitled.toLowerCase(Locale.ROOT).matches("(?s).*increase\\b.*\\bability scores?\\b.*")) {
            // An Ability Score Improvement-like feat, without a title for the increase
            String lower = untitled.toLowerCase(Locale.ROOT);
            abilities = lower.contains("of your choice") ? ContentLists.abilities() : Common.abilities(untitled);
            Matcher by = Pattern.compile("by (\\d)").matcher(lower);
            max = by.find() ? Integer.parseInt(by.group(1)) : 1;
            out.description = untitled.strip();
        } else if (traits.isEmpty() && benefits.isEmpty() && !body.isEmpty()) {
            traits.add(new Parsed.Trait(0, out.name, bodyText)); // one unnamed benefit
        } else {
            out.description = intro.toString().strip();
        }
        out.traits.addAll(traits);
        data.addProperty("repeatable", repeatable);
        data.add("abilities", Common.array(abilities));
        if (max > 0) {
            data.addProperty("max", max);
        }
        return out;
    }
}
