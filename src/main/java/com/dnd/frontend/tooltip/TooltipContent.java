package com.dnd.frontend.tooltip;

import com.dnd.frontend.language.Glossary;

/**
 * What a node shows: a short tooltip on hover, and a full definition (opened with F or by clicking a link).
 * Either part can be empty.
 *
 * @param key        identifies the definition tab, so the same definition isn't opened twice
 * @param title      title of the definition tab
 * @param tooltip    hover text
 * @param definition text of the definition tab
 */
public record TooltipContent(String key, String title, RichText tooltip, RichText definition) {
    public static final TooltipContent EMPTY = new TooltipContent("", "", new RichText(), new RichText());

    /** The glossary entry for an ID (or for a translated text, which is turned back into its ID). */
    public static TooltipContent of(String idOrText) {
        String id = Glossary.resolve(idOrText);
        if (id == null) {
            return EMPTY;
        }
        return new TooltipContent(id, Glossary.title(id), Glossary.summary(id), Glossary.text(id));
    }

    public boolean hasTooltip() {
        return !tooltip.isEmpty();
    }

    public boolean hasDefinition() {
        return !definition.isEmpty();
    }
}
