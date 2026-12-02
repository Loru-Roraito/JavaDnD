package com.dnd.frontend.language;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.dnd.frontend.tooltip.RichText;

/**
 * Turns glossary terms found in plain text into links. The rules (see {@link Glossary}):
 * <ul>
 *   <li>terms are matched case-sensitively, as whole words, longest first;</li>
 *   <li>only the first occurrence of each entry is linked, and never the entry being shown;</li>
 *   <li>inside “quotes”, «quotes» or "quotes" only a whole quoted entry is linked (“Proficiency.”),
 *       never a word that is part of a chapter name (“Damage and Healing”);</li>
 *   <li>a one-word term at the very start of a sentence is skipped ("Creatures that..." is just English);</li>
 *   <li>a term mapped to null is consumed but not linked: that's how never-link phrases hide the words inside them.</li>
 * </ul>
 */
final class AutoLinker {
    private static final String WORD_CHARS = "\\p{L}\\p{N}'’\\-";
    private static final String SENTENCE_END = ".!?\n";
    private static final String[] QUOTE_PAIRS = {"“”", "«»", "\"\""};

    private final Map<String, String> termToId;
    private final Pattern pattern;

    /** @param termToId term -> entry ID, or -> null for phrases that must never be linked */
    AutoLinker(Map<String, String> termToId) {
        this.termToId = termToId;
        String alternatives = termToId.keySet().stream()
            .sorted(Comparator.comparingInt(String::length).reversed()) // longest first: "Bonus Action" before "Action"
            .map(Pattern::quote)
            .collect(Collectors.joining("|"));
        this.pattern = alternatives.isEmpty()
            ? null
            : Pattern.compile("(?<![" + WORD_CHARS + "])(?:" + alternatives + ")(?![" + WORD_CHARS + "])");
    }

    /** True if the text contains a term that would be linked. */
    boolean containsTerm(String text) {
        if (pattern == null) {
            return false;
        }
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            if (termToId.get(matcher.group()) != null) {
                return true;
            }
        }
        return false;
    }

    /** Links the terms of the text. ownId (may be null) is the entry the text belongs to. */
    RichText link(RichText text, String ownId) {
        if (pattern == null) {
            return text;
        }
        Set<String> linked = new HashSet<>();
        if (ownId != null) {
            linked.add(ownId);
        }
        for (RichText.Segment segment : text.segments()) {
            if (segment instanceof RichText.Segment.Link link) {
                linked.add(Glossary.resolve(link.id())); // already linked by hand
            }
        }

        RichText result = new RichText();
        boolean sentenceStart = true;
        for (RichText.Segment segment : text.segments()) {
            switch (segment) {
                case RichText.Segment.Plain plain -> {
                    linkPlain(plain.text(), sentenceStart, linked, result);
                    sentenceStart = endsSentence(plain.text(), sentenceStart);
                }
                case RichText.Segment.NoLink noLink -> {
                    result.noLink(noLink.text());
                    sentenceStart = endsSentence(noLink.text(), sentenceStart);
                }
                case RichText.Segment.Link link -> {
                    result.link(link.id(), link.label());
                    sentenceStart = false;
                }
            }
        }
        return result;
    }

    private void linkPlain(String text, boolean startsSentence, Set<String> linked, RichText result) {
        Matcher matcher = pattern.matcher(text);
        int position = 0;
        while (matcher.find()) {
            String term = matcher.group();
            String id = termToId.get(term);
            if (id == null
                || linked.contains(id)
                || isPartOfQuote(text, matcher.start(), matcher.end())
                || (!term.contains(" ") && isSentenceStart(text, matcher.start(), startsSentence))) {
                continue;
            }
            result.text(text.substring(position, matcher.start())).link(id, term);
            linked.add(id);
            position = matcher.end();
        }
        result.text(text.substring(position));
    }

    /**
     * True if the match is inside quotes but isn't the whole quoted text: "Damage" in “Damage and Healing”
     * (a chapter) is skipped, “Proficiency” or “Speed.” (an entry) is not.
     */
    private static boolean isPartOfQuote(String text, int start, int end) {
        int[] quote = enclosingQuote(text, start);
        if (quote == null) {
            return false;
        }
        String quoted = text.substring(quote[0], quote[1]).strip().replaceAll("[.,;:!?]+$", "");
        return !quoted.equals(text.substring(start, end));
    }

    /** Start and end of the quoted text around the index, or null if it isn't in quotes. */
    private static int[] enclosingQuote(String text, int index) {
        for (String pair : QUOTE_PAIRS) {
            char open = pair.charAt(0);
            char close = pair.charAt(1);
            int openIndex;
            if (open == close) { // "straight quotes": inside if an odd number of them comes before
                long before = text.substring(0, index).chars().filter(c -> c == open).count();
                if (before % 2 == 0) {
                    continue;
                }
                openIndex = text.lastIndexOf(open, index - 1);
            } else {
                openIndex = text.lastIndexOf(open, index - 1);
                if (openIndex < 0 || text.lastIndexOf(close, index - 1) > openIndex) {
                    continue;
                }
            }
            int closeIndex = text.indexOf(close, index);
            return new int[] {openIndex + 1, closeIndex < 0 ? text.length() : closeIndex};
        }
        return null;
    }

    private static boolean isSentenceStart(String text, int index, boolean textStartsSentence) {
        int i = index;
        while (i > 0 && (text.charAt(i - 1) == ' ' || text.charAt(i - 1) == '\t')) {
            i--;
        }
        return i == 0 ? textStartsSentence : SENTENCE_END.indexOf(text.charAt(i - 1)) >= 0;
    }

    private static boolean endsSentence(String text, boolean previous) {
        String trimmed = text.replaceAll("[ \\t]+$", "");
        if (trimmed.isEmpty()) {
            return previous;
        }
        return SENTENCE_END.indexOf(trimmed.charAt(trimmed.length() - 1)) >= 0;
    }
}
