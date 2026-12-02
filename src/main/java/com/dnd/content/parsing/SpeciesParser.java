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
 * Reads a species copied from a web page:
 * <pre>
 * Elf
 * (description)
 * Creature Type: Humanoid
 * Size: Medium (about 5-6 feet tall)
 * Speed: 30 feet
 * As an Elf, you have these special traits.
 * Darkvision. You have Darkvision with a range of 60 feet.      (the darkvision range, not a feature)
 * Elven Lineage. You are part of a lineage...                  (a feature)
 * Lineage	Level 1	Level 3	Level 5                               (a table: one lineage per row)
 * Drow	The range of your Darkvision increases...	Faerie Fire	Darkness
 * </pre>
 */
public final class SpeciesParser {
    private static final String[] LABELS = {"Creature Type", "Size", "Speed"};

    private SpeciesParser() {}

    public static Parsed parse(String input) {
        WebText text = new WebText(input);
        List<String> lines = text.lines();
        Parsed out = new Parsed();
        JsonObject data = out.data;
        out.name = Common.name(text);

        String type = text.field("Creature Type");
        String typeId = type == null ? null : NameLookup.find(type, ContentLists.CREATURE_TYPES);
        if (type != null && typeId == null) {
            out.note("Creature type not recognized: " + type);
        }
        data.addProperty("type", typeId == null ? "HUMANOID" : typeId);

        List<String> sizes = new ArrayList<>();
        String size = text.field("Size");
        if (size != null) {
            String beforeDetails = size.replaceAll("\\(.*\\)", "").toLowerCase(Locale.ROOT);
            for (String candidate : ContentLists.SIZES) {
                if (beforeDetails.matches(".*\\b" + candidate.toLowerCase(Locale.ROOT) + "\\b.*")) {
                    sizes.add(candidate);
                }
            }
        }
        if (sizes.isEmpty()) {
            out.note("Size not found: Medium used");
            sizes.add("MEDIUM");
        }
        data.add("size", Common.array(sizes));

        String speed = text.field("Speed");
        data.addProperty("speed", WebText.firstNumber(speed, 30));

        // Features: titled paragraphs after the last stat line
        int start = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (WebText.labelValue(lines.get(i), LABELS) != null) {
                start = i + 1;
            }
        }
        int tableStart = -1;
        for (int i = start; i < lines.size(); i++) {
            if (WebText.isTableRow(lines.get(i))) {
                tableStart = i;
                break;
            }
        }
        int end = tableStart >= 0 ? tableStart : lines.size();
        StringBuilder intro = new StringBuilder();
        List<Parsed.Trait> features = Common.titledFeatures(lines, start, end, Set.of(), intro);
        int darkvision = 0;
        for (Parsed.Trait feature : features) {
            if (feature.name().equalsIgnoreCase("Darkvision")) {
                Matcher range = Pattern.compile("(\\d+) (?:feet|ft)").matcher(feature.text());
                darkvision = range.find() ? Integer.parseInt(range.group(1)) : 60;
            } else {
                out.traits.add(feature);
            }
        }
        if (darkvision > 0) {
            data.addProperty("darkvision", darkvision);
        }

        // The description: lines before the stats
        StringBuilder description = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (WebText.labelValue(line, LABELS) != null) {
                break;
            }
            if (!line.strip().equals(out.name) && !WebText.isSourceLine(line) && !WebText.isTableRow(line)) {
                description.append(line.strip()).append('\n');
            }
        }
        out.description = description.toString().strip();

        if (tableStart >= 0) {
            lineages(lines, tableStart, out);
        }
        return out;
    }

    /** A table with one lineage per row: the first cell is its name, every other cell a feature (named after its column). */
    private static void lineages(List<String> lines, int headerIndex, Parsed out) {
        List<String> header = WebText.cells(lines.get(headerIndex));
        for (int i = headerIndex + 1; i < lines.size() && WebText.isTableRow(lines.get(i)); i++) {
            List<String> cells = WebText.cells(lines.get(i));
            if (cells.isEmpty() || cells.get(0).isEmpty()) {
                continue;
            }
            List<Parsed.Trait> traits = new ArrayList<>();
            for (int column = 1; column < cells.size(); column++) {
                String columnName = column < header.size() ? header.get(column) : String.valueOf(column);
                int level = WebText.firstNumber(columnName, 0);
                traits.add(new Parsed.Trait(level, cells.get(0) + " (" + columnName + ")", cells.get(column)));
            }
            out.lineages.add(new Parsed.Lineage(cells.get(0), traits));
        }
        // Lines after the table are more features
        int after = headerIndex + 1;
        while (after < lines.size() && WebText.isTableRow(lines.get(after))) {
            after++;
        }
        for (Parsed.Trait feature : Common.titledFeatures(lines, after, lines.size(), Set.of("Darkvision"), null)) {
            out.traits.add(feature);
        }
    }
}
