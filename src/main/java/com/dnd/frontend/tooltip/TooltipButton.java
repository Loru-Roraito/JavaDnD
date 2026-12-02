package com.dnd.frontend.tooltip;

import com.dnd.frontend.language.TranslationManager;

import javafx.scene.control.Button;

/** A Button with the tooltip of a glossary entry. */
public class TooltipButton extends Button {
    /** Shows the translation of the ID, with its tooltip. */
    public TooltipButton(String id) {
        this(TranslationManager.getTranslation(id), id);
    }

    /** Shows the given text, with the tooltip of the ID. */
    public TooltipButton(String text, String id) {
        super(text);
        setMinWidth(USE_PREF_SIZE); // never shrink a button to "..." when space is short
        setTooltipId(id);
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
