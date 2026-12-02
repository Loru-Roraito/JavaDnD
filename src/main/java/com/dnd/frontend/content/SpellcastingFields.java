package com.dnd.frontend.content;

import java.util.ArrayList;
import java.util.List;

import com.dnd.content.ContentLists;
import com.dnd.content.CustomContent;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.CheckBox;

/**
 * The spellcasting fields shared by classes and subclasses:
 * <pre>
 * "spell_levels": 1 full caster, 2 half caster (Paladin), 3 third caster (Eldritch Knight)
 * "spellcasting": the ability, "spell_class": whose spell list (if not its own)
 * "change": when prepared spells can be changed (LONG_REST / LEVEL_UP), "limited": only one at a time
 * "cantrips", "prepared": numbers per level
 * "spell_slots": Pact Magic slots, {"level": [slots of level 1..9]}
 * </pre>
 */
class SpellcastingFields {
    private static final List<String> CASTER_TYPES = List.of("CASTER_NONE", "CASTER_FULL", "CASTER_HALF", "CASTER_THIRD");

    private final TooltipComboBox casterType = new TooltipComboBox(FXCollections.observableArrayList(CASTER_TYPES), false);
    private final TooltipComboBox ability;
    private final ObservableList<String> spellLists = FXCollections.observableArrayList();
    private final TooltipComboBox spellList = new TooltipComboBox(spellLists);
    private final TooltipComboBox change = new TooltipComboBox(FXCollections.observableArrayList(ContentLists.PREPARATION_CHANGES), false);
    private final CheckBox limited = new CheckBox(ElementEditor.translate("LIMITED_CHANGE"));
    private final LevelValues cantrips = new LevelValues();
    private final LevelValues prepared = new LevelValues();
    private final LevelValues pactSlots = new LevelValues();
    private final LevelValues pactLevel = new LevelValues();

    SpellcastingFields() {
        List<String> abilities = new ArrayList<>(List.of("NONE"));
        abilities.addAll(ContentLists.abilities());
        ability = new TooltipComboBox(FXCollections.observableArrayList(abilities), false);
        refreshClasses();
        CustomContent.addListener(this::refreshClasses);
        clear();
    }

    private void refreshClasses() {
        String selected = spellList.getValue();
        List<String> lists = new ArrayList<>(List.of("NONE"));
        lists.addAll(ContentLists.classes());
        spellLists.setAll(lists);
        spellList.updateCombinedItems();
        spellList.setValue(selected);
    }

    void addTo(Form form) {
        form.section("SPELLCASTING");
        form.row("CASTER_TYPE", casterType);
        form.row("SPELLCASTING_ABILITY", ability);
        form.row("SPELL_LIST", spellList);
        form.row("CHANGE_PREPARED_SPELLS", change);
        form.row("LIMITED_CHANGE", limited);
        form.row("CANTRIPS", cantrips);
        form.row("PREPARED_SPELLS", prepared);
        form.row("PACT_SLOTS", pactSlots);
        form.row("PACT_SLOT_LEVEL", pactLevel);
    }

    void clear() {
        casterType.setValue("CASTER_NONE");
        ability.setValue("NONE");
        spellList.setValue("NONE");
        change.setValue("LONG_REST");
        limited.setSelected(false);
        cantrips.clear();
        prepared.clear();
        pactSlots.clear();
        pactLevel.clear();
    }

    void fill(JsonObject data) {
        casterType.setValue(CASTER_TYPES.get(Math.max(0, Math.min(3, Json.integer(data, "spell_levels", 0)))));
        String abilityValue = Json.string(data, "spellcasting");
        ability.setValue(abilityValue.isEmpty() ? "NONE" : abilityValue);
        String list = Json.string(data, "spell_class");
        spellList.setValue(list.isEmpty() ? "NONE" : list);
        if (!Json.string(data, "change").isEmpty()) {
            change.setValue(Json.string(data, "change"));
        }
        limited.setSelected(Json.bool(data, "limited"));
        cantrips.setValues(Json.ints(data, "cantrips"));
        prepared.setValues(Json.ints(data, "prepared"));

        // Pact Magic: for each level, how many slots and of which level
        JsonObject slots = Json.object(data, "spell_slots");
        if (slots.size() > 0) {
            int[] counts = new int[LevelValues.LEVELS];
            int[] levels = new int[LevelValues.LEVELS];
            for (int level = 1; level <= LevelValues.LEVELS; level++) {
                JsonElement row = slots.get(String.valueOf(level));
                if (row != null && row.isJsonArray()) {
                    JsonArray array = row.getAsJsonArray();
                    for (int i = 0; i < array.size(); i++) {
                        if (array.get(i).getAsInt() > 0) {
                            counts[level - 1] = array.get(i).getAsInt();
                            levels[level - 1] = i + 1;
                        }
                    }
                }
            }
            pactSlots.setValues(counts);
            pactLevel.setValues(levels);
        }
    }

    /** Writes the fields; throws IllegalArgumentException for wrong numbers. */
    void collect(JsonObject data) {
        Json.putNonZero(data, "spell_levels", CASTER_TYPES.indexOf(casterType.getValue()));
        String abilityValue = ability.getValue();
        Json.putText(data, "spellcasting", "NONE".equals(abilityValue) ? "" : abilityValue);
        String list = spellList.getValue();
        Json.putText(data, "spell_class", list == null || "NONE".equals(list) ? "" : list);
        boolean casts = data.has("spellcasting");
        if (casts) {
            data.addProperty("change", change.getValue());
            data.addProperty("limited", limited.isSelected());
        } else {
            data.remove("change");
            data.remove("limited");
        }
        Json.putInts(data, "cantrips", cantrips.getValues());
        Json.putInts(data, "prepared", prepared.getValues());

        int[] counts = pactSlots.getValues();
        int[] levels = pactLevel.getValues();
        if (counts == null || levels == null) {
            data.remove("spell_slots");
        } else {
            JsonObject slots = new JsonObject();
            slots.add("0", Json.array(new int[9]));
            for (int level = 1; level <= LevelValues.LEVELS; level++) {
                int[] row = new int[9];
                int slotLevel = levels[level - 1];
                if (slotLevel >= 1 && slotLevel <= 9) {
                    row[slotLevel - 1] = counts[level - 1];
                }
                slots.add(String.valueOf(level), Json.array(row));
            }
            data.add("spell_slots", slots);
        }
    }
}
