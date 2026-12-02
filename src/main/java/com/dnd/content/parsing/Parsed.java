package com.dnd.content.parsing;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;

/**
 * What a parser understood of a pasted text. The editors show it in their fields, so it can be
 * checked and corrected before saving.
 */
public final class Parsed {
    /** A feature: "Level 3: Frenzy" -> level 3, name "Frenzy", and its text. Level 0 if the text didn't say. */
    public record Trait(int level, String name, String text) {}

    /** A lineage (or ancestry...) found in a species text, with its features. */
    public record Lineage(String name, List<Trait> traits) {}

    public String name = "";
    public String description = "";
    /** Data in the same format as the JSON files, read by the editor like a saved element. */
    public final JsonObject data = new JsonObject();
    public final List<Trait> traits = new ArrayList<>();
    public final List<Lineage> lineages = new ArrayList<>();
    /** Spells: the material component. */
    public String material = "";
    /** IDs that appeared in the text but don't exist yet (e.g. an unknown item), with the name read for them. */
    public final Map<String, String> newNames = new LinkedHashMap<>();
    /** What couldn't be understood, shown to the user. */
    public final List<String> notes = new ArrayList<>();

    public void note(String text) {
        if (text != null && !text.isBlank() && !notes.contains(text)) {
            notes.add(text);
        }
    }
}
