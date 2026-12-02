package com.dnd.content.parsing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Text copied from a web page (wikidot and similar), split into lines that the parsers can read.
 *
 * <p>Browsers copy a page as plain text: one line per paragraph or heading, and table rows with
 * their cells separated by tabs. Labels ("Casting Time: Action") are read from the start of a line.
 */
public final class WebText {
    private static final Pattern NUMBER = Pattern.compile("[-+]?\\d+");
    private static final Pattern ORDINAL = Pattern.compile("(\\d+)(st|nd|rd|th)?", Pattern.CASE_INSENSITIVE);
    private static final String[] NUMBER_WORDS = {
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten"
    };

    private final List<String> lines = new ArrayList<>();

    public WebText(String text) {
        for (String line : clean(text).split("\n")) {
            String stripped = line.strip();
            if (!stripped.isEmpty()) {
                lines.add(line.replaceAll("^[ ]+|[ ]+$", "")); // keep tabs: they separate table cells
            }
        }
    }

    /** Same characters everywhere: straight quotes, normal spaces, \n line breaks. */
    public static String clean(String text) {
        if (text == null) {
            return "";
        }
        return text
            .replace("\r\n", "\n").replace('\r', '\n')
            .replace(' ', ' ').replace(' ', ' ').replace(' ', ' ')
            .replace('’', '\'').replace('‘', '\'')
            .replace('“', '"').replace('”', '"')
            .replace("​", "");
    }

    public List<String> lines() {
        return lines;
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    /** Index of the first line that starts with one of the labels, or -1. */
    public int find(String... labels) {
        for (int i = 0; i < lines.size(); i++) {
            if (labelValue(lines.get(i), labels) != null) {
                return i;
            }
        }
        return -1;
    }

    /** The value of a "Label: value" (or "Label<tab>value") line, or null if there is none. */
    public String field(String... labels) {
        int index = find(labels);
        return index < 0 ? null : labelValue(lines.get(index), labels);
    }

    /** "Casting Time: 1 action" with label "Casting Time" -> "1 action". Null if the line has another label. */
    public static String labelValue(String line, String... labels) {
        String trimmed = line.strip();
        for (String label : labels) {
            if (trimmed.length() > label.length()
                    && trimmed.regionMatches(true, 0, label, 0, label.length())) {
                String rest = trimmed.substring(label.length());
                Matcher separator = Pattern.compile("^\\s*(?:\\([^)]*\\))?\\s*[:.\\t]\\s*").matcher(rest);
                if (separator.find()) {
                    return rest.substring(separator.end()).strip();
                }
                if (rest.startsWith("\t")) {
                    return rest.strip();
                }
            }
        }
        return null;
    }

    /** Table cells of a line (tab-separated), trimmed. */
    public static List<String> cells(String line) {
        List<String> cells = new ArrayList<>();
        for (String cell : line.split("\t")) {
            cells.add(cell.strip());
        }
        return cells;
    }

    public static boolean isTableRow(String line) {
        return line.contains("\t");
    }

    /** "Source: Player's Handbook" and similar lines that aren't part of the element. */
    public static boolean isSourceLine(String line) {
        String lower = line.strip().toLowerCase(Locale.ROOT);
        return lower.startsWith("source:") || lower.startsWith("source ") && lower.length() < 60;
    }

    /** The first number in the text ("D12 per level" -> 12), or the default. */
    public static int firstNumber(String text, int defaultValue) {
        if (text == null) {
            return defaultValue;
        }
        Matcher matcher = NUMBER.matcher(text);
        return matcher.find() ? Integer.parseInt(matcher.group().replace("+", "")) : defaultValue;
    }

    /** A table cell as a number: "—" or "-" is 0, "+2" is 2, "1st" is 1. */
    public static int cellNumber(String cell) {
        if (cell == null) {
            return 0;
        }
        Matcher matcher = ORDINAL.matcher(cell.strip().replace("+", ""));
        if (matcher.lookingAt()) {
            return Integer.parseInt(matcher.group(1));
        }
        return 0;
    }

    /** "two" -> 2, "a" -> 1, "3" -> 3, or the default. */
    public static int count(String word, int defaultValue) {
        if (word == null) {
            return defaultValue;
        }
        String lower = word.strip().toLowerCase(Locale.ROOT);
        if (lower.equals("a") || lower.equals("an")) {
            return 1;
        }
        for (int i = 0; i < NUMBER_WORDS.length; i++) {
            if (lower.equals(NUMBER_WORDS[i])) {
                return i;
            }
        }
        return firstNumber(lower, defaultValue);
    }

    /**
     * Splits a list written in English: "A, B, and C" / "A or B" -> [A, B, C].
     * Commas inside parentheses don't split ("Book (history, prayers)").
     */
    public static List<String> splitList(String text) {
        List<String> parts = new ArrayList<>();
        if (text == null) {
            return parts;
        }
        StringBuilder current = new StringBuilder();
        int depth = 0;
        for (char c : text.toCharArray()) {
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth = Math.max(0, depth - 1);
            }
            if ((c == ',' || c == ';') && depth == 0) {
                parts.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        parts.add(current.toString());

        List<String> result = new ArrayList<>();
        for (String part : parts) {
            for (String piece : part.split("(?i)\\s+(?:and|or)\\s+(?![^(]*\\))")) {
                String clean = piece.strip().replaceAll("(?i)^(?:and|or)\\s+", "").replaceAll("[.]$", "").strip();
                if (!clean.isEmpty()) {
                    result.add(clean);
                }
            }
        }
        return result;
    }

    /**
     * A paragraph that starts with a bold title, as wikidot writes features and benefits:
     * "Punch and Grab. When you hit..." -> ["Punch and Grab", "When you hit..."]. Null if it has no title.
     */
    public static String[] titledParagraph(String line) {
        Matcher matcher = Pattern.compile("^([A-Z][A-Za-z0-9'()\\-/ ,]{1,60}?)\\.\\s+(.+)$").matcher(line.strip());
        if (!matcher.matches()) {
            return null;
        }
        String title = matcher.group(1).strip();
        String[] words = title.split("\\s+");
        if (words.length > 8) {
            return null;
        }
        // Every word capitalized, except small ones ("Breath of the Dragon"): otherwise it's a normal sentence
        for (String word : words) {
            String bare = word.replaceAll("[^A-Za-z0-9]", "");
            if (bare.isEmpty() || Character.isUpperCase(bare.charAt(0)) || Character.isDigit(bare.charAt(0))) {
                continue;
            }
            if (!bare.matches("(?i)of|the|and|or|to|a|an|in|on|for|with|at|by|from|into|vs")) {
                return null;
            }
        }
        return new String[] {title, matcher.group(2).strip()};
    }
}
