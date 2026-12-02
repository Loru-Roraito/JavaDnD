package com.dnd.frontend.tooltip;

import com.dnd.frontend.language.Glossary;

import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

/** Turns a {@link RichText} into JavaFX nodes. Links get the "glossary-link" style class (see styles.css). */
public final class RichTextRenderer {
    public static final String LINK_STYLE_CLASS = "glossary-link";

    private RichTextRenderer() {}

    public static TextFlow render(RichText richText) {
        TextFlow textFlow = new TextFlow();
        appendTo(textFlow, richText);
        return textFlow;
    }

    /** Adds the text at the end of an existing TextFlow. */
    public static void appendTo(TextFlow textFlow, RichText richText) {
        for (RichText.Segment segment : richText.segments()) {
            textFlow.getChildren().add(switch (segment) {
                case RichText.Segment.Plain plain -> new Text(plain.text());
                case RichText.Segment.NoLink noLink -> new Text(noLink.text());
                case RichText.Segment.Link link -> linkText(link);
            });
        }
    }

    private static Text linkText(RichText.Segment.Link link) {
        String id = Glossary.resolve(link.id());
        String label = link.label() != null ? link.label() : Glossary.title(id != null ? id : link.id());
        Text text = new Text(label);
        if (Glossary.hasContent(id)) {
            text.getStyleClass().add(LINK_STYLE_CLASS);
            Tooltips.install(text, id);
            Tooltips.openDefinitionOnClick(text);
        }
        return text;
    }
}
