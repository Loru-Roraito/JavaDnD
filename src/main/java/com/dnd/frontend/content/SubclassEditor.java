package com.dnd.frontend.content;

import java.io.IOException;

import com.dnd.content.ContentType;
import com.dnd.content.CustomContent;
import com.dnd.content.parsing.ClassParser;
import com.dnd.content.parsing.Parsed;
import com.google.gson.JsonObject;

/** Subclasses: features, extra fighting styles and, for some, spellcasting (e.g. Eldritch Knight). */
class SubclassEditor extends ElementEditor {
    private final LevelList fightingStyles = new LevelList();
    private final SpellcastingFields spellcasting = new SpellcastingFields();
    private final TraitTable traits = new TraitTable(true);

    SubclassEditor() {
        super(ContentType.SUBCLASS);
        form.row("FIGHTING_STYLE_LEVELS", fightingStyles);
        spellcasting.addTo(form);
        form.section("FEATURES");
        addDescriptionRow();
        form.wide(traits);
    }

    @Override
    protected String defaultId(String name, String parent) {
        String classBase = CustomContent.baseName(ContentType.CLASS, parent);
        String own = CustomContent.normalize(name);
        return ContentType.SUBCLASS.prefix() + classBase + "_" + own;
    }

    @Override
    protected Parsed parse(String text) {
        return ClassParser.parseSubclass(text);
    }

    @Override
    protected void clearFields() {
        fightingStyles.clear();
        spellcasting.clear();
        traits.clear();
    }

    @Override
    protected void fill(JsonObject data) {
        fightingStyles.setLevels(Json.ints(data, "fighting_styles"));
        spellcasting.fill(data);
        traits.load(SpeciesEditor.levels(Json.object(data, "traits")));
    }

    @Override
    protected void fillParsed(Parsed parsed) {
        traits.load(parsed.traits);
    }

    @Override
    protected void collect(JsonObject data, String id) throws IOException {
        Json.putInts(data, "fighting_styles", fightingStyles.getLevels());
        spellcasting.collect(data);
        data.add("traits", SpeciesEditor.toObject(traits.save(CustomContent.baseName(ContentType.SUBCLASS, id))));
    }

    @Override
    protected void rebase(String oldBase, String newBase) {
        traits.rebase(oldBase, newBase);
    }
}
