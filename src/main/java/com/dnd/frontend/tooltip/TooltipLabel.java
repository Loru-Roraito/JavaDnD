package com.dnd.frontend.tooltip;

import com.dnd.frontend.language.TranslationManager;
import com.dnd.utils.items.Item;
import com.dnd.utils.items.Spell;

import javafx.scene.control.Label;

/** A Label with the tooltip of a glossary entry (or of a spell / item). */
public class TooltipLabel extends Label {
    /** Shows the translation of the ID, with its tooltip. */
    public TooltipLabel(String id) {
        this(TranslationManager.getTranslation(id), id);
    }

    /** Shows the given text, with the tooltip of the ID. */
    public TooltipLabel(String text, String id) {
        super(text);
        setTooltipId(id);
    }

    public TooltipLabel(Spell spell) {
        super(TranslationManager.getTranslation(spell.getName()));
        Tooltips.install(this, () -> GameTooltips.spell(spell));
    }

    public TooltipLabel(Item item) {
        super(TranslationManager.getTranslation(item.getName()));
        Tooltips.install(this, () -> GameTooltips.item(item));
    }

    /** Changes the tooltip, keeping the text. */
    public void setTooltipId(String id) {
        Tooltips.install(this, id);
    }

    /** Changes both the text (to the translation of the ID) and the tooltip. */
    public void setTextId(String id) {
        setText(TranslationManager.getTranslation(id));
        setTooltipId(id);
    }
}
