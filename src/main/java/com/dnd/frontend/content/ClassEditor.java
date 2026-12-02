package com.dnd.frontend.content;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dnd.content.ContentLists;
import com.dnd.content.ContentType;
import com.dnd.content.CustomContent;
import com.dnd.content.parsing.ClassParser;
import com.dnd.content.parsing.Parsed;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.dnd.utils.items.ItemEntry;
import com.google.gson.JsonObject;

import javafx.collections.FXCollections;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

/** Classes: core traits, multiclassing, progression, spellcasting and features. Subclasses have their own section. */
class ClassEditor extends ElementEditor {
    private final TooltipComboBox hitDie = new TooltipComboBox(FXCollections.observableArrayList("6", "8", "10", "12"), false);
    private final CheckList primary = new CheckList(ContentLists.abilities());
    private final CheckBox bothPrimary = new CheckBox(translate("BOTH_ABILITIES"));
    private final CheckList saves = new CheckList(ContentLists.abilities());
    private final CheckList skills = new CheckList(ContentLists.skills());
    private final TextField skillCount = SpeciesEditor.numberField();
    private final CheckList weapons = new CheckList(ContentLists.weaponCategories());
    private final CheckList armors = new CheckList(ContentLists.ARMOR_CATEGORIES);
    private final EntryList tools = new EntryList(ContentLists::tools, "ITEM_");
    private final EntryList equipment = new EntryList(ContentLists::equipment, "ITEM_");
    private final TextField gold = SpeciesEditor.numberField();

    private final CheckList extraWeapons = new CheckList(ContentLists.weaponCategories());
    private final CheckList extraArmors = new CheckList(ContentLists.ARMOR_CATEGORIES);
    private final EntryList extraTools = new EntryList(ContentLists::tools, "ITEM_");
    private final TextField extraSkills = SpeciesEditor.numberField();

    private final LevelList featLevels = new LevelList();
    private final LevelList fightingStyles = new LevelList();
    private final LevelValues masteries = new LevelValues();
    private final SpellcastingFields spellcasting = new SpellcastingFields();
    private final TraitTable traits = new TraitTable(true);
    private final Label subclasses = new Label();

    ClassEditor() {
        super(ContentType.CLASS);
        form.row("HIT_DIE", hitDie);
        HBox primaryRow = Layouts.row();
        primaryRow.getChildren().addAll(primary, bothPrimary);
        form.row("PRIMARY_ABILITY", primaryRow);
        form.row("SAVING_THROWS", saves);
        form.row("SKILLS", skills);
        form.row("SKILLS_TO_CHOOSE", skillCount);
        form.row("WEAPON_PROFICIENCIES", weapons);
        form.row("ARMOR_TRAINING", armors);
        form.row("TOOL_PROFICIENCIES", tools);
        form.row("EQUIPMENT_A", equipment);
        form.row("EQUIPMENT_B", gold);

        form.section("MULTICLASSING");
        form.row("WEAPON_PROFICIENCIES", extraWeapons);
        form.row("ARMOR_TRAINING", extraArmors);
        form.row("TOOL_PROFICIENCIES", extraTools);
        form.row("SKILLS_TO_CHOOSE", extraSkills);

        form.section("PROGRESSION");
        form.row("FEAT_LEVELS", featLevels);
        form.row("FIGHTING_STYLE_LEVELS", fightingStyles);
        form.row("WEAPON_MASTERIES", masteries);
        spellcasting.addTo(form);

        form.section("FEATURES");
        subclasses.setWrapText(true);
        form.row("SUBCLASSES", subclasses);
        addDescriptionRow();
        form.wide(traits);
        clearFields();
    }

    @Override
    protected Parsed parse(String text) {
        return ClassParser.parseClass(text);
    }

    @Override
    protected void clearFields() {
        hitDie.setValue("8");
        primary.select(List.of());
        bothPrimary.setSelected(false);
        saves.select(List.of());
        skills.select(List.of());
        skillCount.setText("2");
        weapons.select(List.of());
        armors.select(List.of());
        tools.clear();
        equipment.clear();
        gold.clear();
        extraWeapons.select(List.of());
        extraArmors.select(List.of());
        extraTools.clear();
        extraSkills.clear();
        featLevels.setLevels(new int[] {4, 8, 12, 16, 19});
        fightingStyles.clear();
        masteries.clear();
        spellcasting.clear();
        traits.clear();
        subclasses.setText(translate("NO_SUBCLASSES"));
    }

    @Override
    protected void fill(JsonObject data) {
        hitDie.setValue(String.valueOf(Json.integer(data, "hit_die", 8)));
        primary.select(Json.strings(data, "primary_ability"));
        bothPrimary.setSelected(Json.bool(data, "both_abilities"));
        saves.select(Json.strings(data, "abilities"));
        skills.select(Json.strings(data, "skills"));
        skillCount.setText(String.valueOf(Json.integer(data, "skills_number", 2)));
        weapons.select(Json.strings(data, "weapons"));
        armors.select(Json.strings(data, "armors"));
        tools.setEntries(group(Json.strings(data, "tools")));
        equipment.setEntries(Json.strings(data, "equipment"));
        int goldValue = Json.integer(data, "gold", 0);
        gold.setText(goldValue > 0 ? String.valueOf(goldValue) : "");
        extraWeapons.select(Json.strings(data, "extra_weapons"));
        extraArmors.select(Json.strings(data, "extra_armors"));
        extraTools.setEntries(group(Json.strings(data, "extra_tools")));
        int more = Json.integer(data, "more_skills", 0);
        extraSkills.setText(more > 0 ? String.valueOf(more) : "");
        featLevels.setLevels(Json.ints(data, "feats"));
        fightingStyles.setLevels(Json.ints(data, "fighting_styles"));
        masteries.setValues(Json.ints(data, "masteries"));
        spellcasting.fill(data);
        traits.load(SpeciesEditor.levels(Json.object(data, "traits")));

        List<String> names = new ArrayList<>();
        for (String id : Json.object(data, "subclasses").keySet()) {
            names.add(CustomContent.name(id).isEmpty() ? id : CustomContent.name(id));
        }
        subclasses.setText((names.isEmpty() ? translate("NO_SUBCLASSES") : String.join(", ", names)) + "\n" + translate("SUBCLASSES_HINT"));
    }

    @Override
    protected void fillParsed(Parsed parsed) {
        traits.load(parsed.traits);
        tools.addNames(parsed.newNames);
        equipment.addNames(parsed.newNames);
        extraTools.addNames(parsed.newNames);
    }

    @Override
    protected void collect(JsonObject data, String id) throws IOException {
        data.addProperty("hit_die", Integer.parseInt(hitDie.getValue()));
        data.add("primary_ability", Json.array(primary.selected()));
        if (primary.selected().size() > 1) {
            data.addProperty("both_abilities", bothPrimary.isSelected());
        } else {
            data.remove("both_abilities");
        }
        data.add("abilities", Json.array(saves.selected()));
        data.add("skills", Json.array(skills.selected()));
        data.addProperty("skills_number", ItemEditor.parse(skillCount, 2));
        data.add("weapons", Json.array(weapons.selected()));
        Json.putList(data, "armors", armors.selected());
        Json.putList(data, "tools", ungroup(tools.getEntries()));
        data.add("equipment", Json.array(equipment.getEntries()));
        data.addProperty("gold", ItemEditor.parse(gold, 0));
        newNames.putAll(tools.getNewNames());
        newNames.putAll(equipment.getNewNames());
        newNames.putAll(extraTools.getNewNames());

        Json.putList(data, "extra_weapons", extraWeapons.selected());
        Json.putList(data, "extra_armors", extraArmors.selected());
        Json.putList(data, "extra_tools", ungroup(extraTools.getEntries()));
        Json.putNonZero(data, "more_skills", ItemEditor.parse(extraSkills, 0));

        data.add("feats", Json.array(featLevels.getLevels()));
        Json.putInts(data, "fighting_styles", fightingStyles.getLevels());
        Json.putInts(data, "masteries", masteries.getValues());
        spellcasting.collect(data);

        data.add("traits", SpeciesEditor.toObject(traits.save(CustomContent.baseName(ContentType.CLASS, id))));
        if (!data.has("subclasses")) {
            data.add("subclasses", new JsonObject()); // the app expects the key
        }
    }

    @Override
    protected void rebase(String oldBase, String newBase) {
        traits.rebase(oldBase, newBase);
    }

    /** ["MUSICAL_INSTRUMENTS", "MUSICAL_INSTRUMENTS"] -> ["2 MUSICAL_INSTRUMENTS"] (how the entry list shows them). */
    private static List<String> group(List<String> ids) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        ids.forEach(id -> counts.merge(id, 1, Integer::sum));
        List<String> entries = new ArrayList<>();
        counts.forEach((id, count) -> entries.add(new ItemEntry(count, id).toString()));
        return entries;
    }

    /** The other way round: each tool once per choice. */
    private static List<String> ungroup(List<String> entries) {
        List<String> ids = new ArrayList<>();
        for (String entry : entries) {
            ItemEntry parsed = ItemEntry.parse(entry);
            for (int i = 0; i < parsed.quantity(); i++) {
                ids.add(parsed.name());
            }
        }
        return ids;
    }
}
