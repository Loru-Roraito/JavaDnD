package com.dnd.frontend.tooltip;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Text made of plain parts and links to glossary entries.
 *
 * <p>Build it in code with {@link #text(String)} and {@link #link(String)}, or read it from a
 * resource file with {@link #parse(String)}, which understands two forms:
 * <ul>
 *   <li>{@code [[ID]]}: a link to the entry ID, shown with the entry's title (its translation)</li>
 *   <li>{@code [[ID|shown text]]}: a link to the entry ID, shown with the given text</li>
 *   <li>{@code [[|some text]]}: plain text that is never linked automatically (for homonyms,
 *       see {@link com.dnd.frontend.language.Glossary#parse(String)})</li>
 * </ul>
 * IDs are the same keys used in translations_*.properties (BLINDED, RANGE, ...).
 * A link to an ID that has no glossary entry is shown as plain text, so it starts working
 * on its own as soon as someone adds the entry.
 */
public final class RichText {
    /** One piece of a RichText. */
    public sealed interface Segment {
        /** Text that automatic linking may turn into links. */
        record Plain(String text) implements Segment {}

        /** Text that must stay plain. */
        record NoLink(String text) implements Segment {}

        /** label == null means "use the entry's title". */
        record Link(String id, String label) implements Segment {}
    }

    private static final String OPEN = "[[";
    private static final String CLOSE = "]]";
    private static final char LABEL_SEPARATOR = '|';

    private final List<Segment> segments = new ArrayList<>();

    public RichText text(String text) {
        if (text != null && !text.isEmpty()) {
            segments.add(new Segment.Plain(text));
        }
        return this;
    }

    /** Text that automatic linking must leave alone. */
    public RichText noLink(String text) {
        if (text != null && !text.isEmpty()) {
            segments.add(new Segment.NoLink(text));
        }
        return this;
    }

    /** Link shown with the entry's title. */
    public RichText link(String id) {
        return link(id, null);
    }

    /** Link shown with the given label. */
    public RichText link(String id, String label) {
        if (id != null && !id.isBlank()) {
            segments.add(new Segment.Link(id, label));
        }
        return this;
    }

    /** Links to all the IDs, separated by the given text ("A, B, C"). */
    public RichText links(String[] ids, String separator) {
        boolean first = true;
        for (String id : ids) {
            if (id == null || id.isBlank()) {
                continue;
            }
            if (!first) {
                text(separator);
            }
            link(id);
            first = false;
        }
        return this;
    }

    public RichText append(RichText other) {
        if (other != null) {
            segments.addAll(other.segments);
        }
        return this;
    }

    public List<Segment> segments() {
        return Collections.unmodifiableList(segments);
    }

    public boolean isEmpty() {
        return segments.isEmpty();
    }

    /** Text with markup, e.g. "See [[COVER]] and [[HIDE_ACTION|Hide]]." */
    public static RichText parse(String markup) {
        RichText result = new RichText();
        if (markup == null) {
            return result;
        }
        int position = 0;
        while (position < markup.length()) {
            int open = markup.indexOf(OPEN, position);
            int close = open < 0 ? -1 : markup.indexOf(CLOSE, open + OPEN.length());
            if (open < 0 || close < 0) {
                result.text(markup.substring(position)); // no more (complete) links: the rest is plain
                break;
            }
            result.text(markup.substring(position, open));

            String inside = markup.substring(open + OPEN.length(), close);
            int separator = inside.indexOf(LABEL_SEPARATOR);
            if (separator == 0) {
                result.noLink(inside.substring(1)); // [[|text]]
            } else if (separator < 0) {
                result.link(inside.strip());
            } else {
                result.link(inside.substring(0, separator).strip(), inside.substring(separator + 1));
            }
            position = close + CLOSE.length();
        }
        return result;
    }
}
