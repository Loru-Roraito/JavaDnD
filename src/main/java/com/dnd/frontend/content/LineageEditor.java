package com.dnd.frontend.content;

import java.io.IOException;
import java.util.List;

import com.dnd.content.ContentType;
import com.dnd.content.CustomContent;
import com.dnd.content.parsing.Parsed;
import com.dnd.content.parsing.WebText;
import com.google.gson.JsonObject;

/** Lineages (and similar choices: ancestries, legacies...) of a species, each with its features. */
class LineageEditor extends ElementEditor {
    private final TraitTable traits = new TraitTable(true);

    LineageEditor() {
        super(ContentType.LINEAGE);
        addDescriptionRow();
        form.row("FEATURES", traits);
    }

    @Override
    protected String defaultId(String name, String parent) {
        String species = CustomContent.baseName(ContentType.SPECIES, parent);
        String own = CustomContent.normalize(name).replaceAll("(^|_)" + species + "(_|$)", "$1").replaceAll("^_+|_+$", "");
        return ContentType.LINEAGE.prefix() + species + "_" + (own.isEmpty() ? CustomContent.normalize(name) : own);
    }

    /** A pasted lineage: its name on the first line, then its features ("Name. Text") or a description. */
    @Override
    protected Parsed parse(String text) {
        Parsed parsed = new Parsed();
        WebText web = new WebText(text);
        List<String> lines = web.lines();
        if (lines.isEmpty()) {
            return parsed;
        }
        parsed.name = lines.get(0).strip();
        StringBuilder description = new StringBuilder();
        String name = null;
        StringBuilder featureText = new StringBuilder();
        for (String line : lines.subList(1, lines.size())) {
            String[] titled = WebText.titledParagraph(line);
            if (titled != null) {
                if (name != null) {
                    parsed.traits.add(new Parsed.Trait(1, name, featureText.toString().strip()));
                }
                name = titled[0];
                featureText.setLength(0);
                featureText.append(titled[1]).append('\n');
            } else if (name != null) {
                featureText.append(line.strip()).append('\n');
            } else {
                description.append(line.strip()).append('\n');
            }
        }
        if (name != null) {
            parsed.traits.add(new Parsed.Trait(1, name, featureText.toString().strip()));
        }
        parsed.description = description.toString().strip();
        return parsed;
    }

    @Override
    protected void clearFields() {
        traits.clear();
    }

    @Override
    protected void fill(JsonObject data) {
        traits.load(SpeciesEditor.levels(Json.object(data, "traits")));
    }

    @Override
    protected void fillParsed(Parsed parsed) {
        traits.load(parsed.traits);
    }

    @Override
    protected void collect(JsonObject data, String id) throws IOException {
        data.add("traits", SpeciesEditor.toObject(traits.save(CustomContent.baseName(ContentType.LINEAGE, id))));
    }

    @Override
    protected void rebase(String oldBase, String newBase) {
        traits.rebase(oldBase, newBase);
    }
}
