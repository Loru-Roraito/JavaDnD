package com.dnd.frontend.content;

import java.util.List;

import com.dnd.backend.GroupManager;
import com.dnd.content.ContentLists;
import com.dnd.content.ContentType;
import com.dnd.content.CustomContent;
import com.dnd.content.parsing.BackgroundParser;
import com.dnd.content.parsing.Parsed;
import com.dnd.frontend.NumericFields;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.google.gson.JsonObject;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.TextField;

/** Backgrounds: ability scores, skills, origin feat, tool and starting equipment. */
class BackgroundEditor extends ElementEditor {
    private final CheckList abilities = new CheckList(ContentLists.abilities());
    private final CheckList skills = new CheckList(ContentLists.skills());
    private final ObservableList<String> feats = FXCollections.observableArrayList();
    private final TooltipComboBox feat = new TooltipComboBox(feats);
    private final KeyField tool = new KeyField("TOOL", ContentLists::tools, "ITEM_");
    private final EntryList equipment = new EntryList(ContentLists::equipment, "ITEM_");
    private final TextField gold = new TextField();

    BackgroundEditor() {
        super(ContentType.BACKGROUND);
        form.row("ABILITIES", abilities);
        form.row("SKILLS", skills);
        form.row("FEAT", feat);
        form.row("TOOL", tool);
        form.row("EQUIPMENT_A", equipment);
        gold.setTextFormatter(NumericFields.digits());
        gold.setPromptText(translate("EQUIPMENT_B"));
        form.row("EQUIPMENT_B", gold);
        addDescriptionRow();
        refreshFeats();
        CustomContent.addListener(this::refreshFeats);
    }

    /** Feats a background can give: origin feats, and those only backgrounds give (no type). */
    private void refreshFeats() {
        String selected = feat.getValue();
        GroupManager groups = GroupManager.getInstance();
        feats.setAll(ContentLists.feats().stream()
            .filter(id -> List.of("ORIGIN", "").contains(groups.getString("feats", id, "type")))
            .toList());
        feat.updateCombinedItems();
        feat.setValue(selected);
    }

    @Override
    protected Parsed parse(String text) {
        return BackgroundParser.parse(text);
    }

    @Override
    protected void fillParsed(Parsed parsed) {
        equipment.addNames(parsed.newNames);
    }

    @Override
    protected void clearFields() {
        abilities.select(List.of());
        skills.select(List.of());
        feat.setValue(null);
        tool.clear();
        equipment.clear();
        gold.clear();
    }

    @Override
    protected void fill(JsonObject data) {
        abilities.select(Json.strings(data, "abilities"));
        skills.select(Json.strings(data, "skills"));
        String featId = Json.string(data, "feat");
        feat.setValue(featId.isEmpty() ? null : featId);
        tool.setKey(Json.string(data, "tool"));
        equipment.setEntries(Json.strings(data, "equipment"));
        int goldValue = Json.integer(data, "gold", 0);
        gold.setText(goldValue > 0 ? String.valueOf(goldValue) : "");
    }

    @Override
    protected void collect(JsonObject data, String id) {
        data.add("abilities", Json.array(abilities.selected()));
        data.add("skills", Json.array(skills.selected()));
        data.addProperty("feat", feat.getValue() == null ? "" : feat.getValue());
        String toolId = tool.getKey();
        if (tool.isNew()) {
            newNames.put(toolId, tool.getText().strip());
        }
        data.addProperty("tool", toolId);
        data.add("equipment", Json.array(equipment.getEntries()));
        newNames.putAll(equipment.getNewNames());
        data.addProperty("gold", ItemEditor.parse(gold, 0));
    }
}
