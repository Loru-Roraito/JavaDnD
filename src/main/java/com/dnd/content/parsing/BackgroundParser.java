package com.dnd.content.parsing;

import java.util.List;

import com.dnd.content.ContentLists;
import com.google.gson.JsonObject;

/**
 * Reads a background copied from a web page:
 * <pre>
 * Sage
 * Ability Scores: Constitution, Intelligence, Wisdom
 * Feat: Magic Initiate (Wizard) (see chapter 5)
 * Skill Proficiencies: Arcana and History
 * Tool Proficiency: Calligrapher's Supplies
 * Equipment: Choose A or B: (A) Quarterstaff, Calligrapher's Supplies, ..., 8 GP; or (B) 50 GP
 * You spent your formative years... (description)
 * </pre>
 */
public final class BackgroundParser {
    private static final String[] LABELS = {
        "Ability Scores", "Feat", "Skill Proficiencies", "Tool Proficiency", "Tool Proficiencies", "Equipment"
    };

    private BackgroundParser() {}

    public static Parsed parse(String input) {
        WebText text = new WebText(input);
        Parsed out = new Parsed();
        JsonObject data = out.data;
        out.name = Common.name(text);

        String abilities = text.field("Ability Scores");
        data.add("abilities", Common.array(abilities == null ? List.of() : Common.abilities(abilities)));
        if (abilities == null) {
            out.note("Ability Scores not found");
        }

        String feat = text.field("Feat");
        if (feat != null) {
            String name = feat.replaceAll("(?i)\\(see[^)]*\\)", "").strip();
            String id = NameLookup.find(name, ContentLists.feats());
            if (id == null) {
                out.note("Feat not recognized: " + name + " (create it in Feats first)");
            }
            data.addProperty("feat", id == null ? "" : id);
        }

        String skills = text.field("Skill Proficiencies");
        data.add("skills", Common.array(skills == null ? List.of() : Common.skills(skills, out)));

        String tool = text.field("Tool Proficiency", "Tool Proficiencies");
        List<String> tools = Common.tools(tool, out);
        data.addProperty("tool", tools.isEmpty() ? "" : tools.get(0));

        String equipment = text.field("Equipment");
        data.addProperty("gold", 0);
        Common.equipment(equipment, data, out);

        StringBuilder description = new StringBuilder();
        boolean nameSkipped = false;
        for (String line : text.lines()) {
            if (!nameSkipped && line.strip().equals(out.name)) {
                nameSkipped = true;
                continue;
            }
            if (WebText.labelValue(line, LABELS) == null && !WebText.isSourceLine(line)) {
                description.append(line.strip()).append('\n');
            }
        }
        out.description = description.toString().strip();
        return out;
    }
}
