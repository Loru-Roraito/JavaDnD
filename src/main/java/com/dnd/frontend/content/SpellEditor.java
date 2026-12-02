package com.dnd.frontend.content;

import java.io.IOException;
import java.util.List;

import com.dnd.content.ContentLists;
import com.dnd.content.ContentType;
import com.dnd.content.CustomContent;
import com.dnd.content.CustomTexts;
import com.dnd.content.parsing.Parsed;
import com.dnd.content.parsing.SpellParser;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javafx.collections.FXCollections;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

/** Spells. Ranges are in feet; Self, Touch and Special are separate choices. */
class SpellEditor extends ElementEditor {
    private static final String MATERIALS = "spellMaterials";
    private static final List<String> RANGE_KINDS = List.of("SELF", "TOUCH", "FEET", "SPECIAL");

    private final TooltipComboBox level = new TooltipComboBox(FXCollections.observableArrayList("0", "1", "2", "3", "4", "5", "6", "7", "8", "9"), false);
    private final TooltipComboBox school = new TooltipComboBox(FXCollections.observableArrayList(ContentLists.SCHOOLS));
    private final TextField time = SpeciesEditor.numberField();
    private final TooltipComboBox timeSpan = new TooltipComboBox(FXCollections.observableArrayList(ContentLists.CASTING_TIMES), false);
    private final CheckBox ritual = new CheckBox(translate("RITUAL"));
    private final TooltipComboBox rangeKind = new TooltipComboBox(FXCollections.observableArrayList(RANGE_KINDS), false);
    private final TextField range = SpeciesEditor.numberField();
    private final CheckBox verbal = new CheckBox("V");
    private final CheckBox somatic = new CheckBox("S");
    private final CheckBox material = new CheckBox("M");
    private final TextField materialText = new TextField();
    private final TextField duration = SpeciesEditor.numberField();
    private final TooltipComboBox durationSpan = new TooltipComboBox(FXCollections.observableArrayList(ContentLists.DURATIONS), false);
    private final CheckBox concentration = new CheckBox(translate("CONCENTRATION"));
    private final CheckList lists = new CheckList(ContentLists.classes());

    SpellEditor() {
        super(ContentType.SPELL);
        form.row("LEVEL", level);
        form.row("SCHOOL", school);
        HBox timeRow = Layouts.row();
        timeRow.getChildren().addAll(time, timeSpan, ritual);
        form.row("CASTING_TIME", timeRow);
        HBox rangeRow = Layouts.row();
        rangeRow.getChildren().addAll(rangeKind, range);
        form.row("RANGE", rangeRow);
        HBox componentsRow = Layouts.row();
        materialText.setPromptText(translate("MATERIAL_COMPONENT"));
        HBox.setHgrow(materialText, javafx.scene.layout.Priority.ALWAYS);
        componentsRow.getChildren().addAll(verbal, somatic, material, materialText);
        form.row("COMPONENTS", componentsRow);
        HBox durationRow = Layouts.row();
        durationRow.getChildren().addAll(duration, durationSpan, concentration);
        form.row("DURATION", durationRow);
        form.row("SPELL_LISTS", lists);
        addDescriptionRow();
        descriptionArea.setPrefRowCount(10);

        rangeKind.valueProperty().addListener((_, _, kind) -> range.setDisable(!"FEET".equals(kind)));
        durationSpan.valueProperty().addListener((_, _, span) ->
            duration.setDisable(List.of("INSTANTANEOUS", "DISPELLED", "SPECIAL").contains(span)));
        material.selectedProperty().addListener((_, _, selected) -> materialText.setDisable(!selected));
        CustomContent.addListener(() -> lists.setItems(ContentLists.classes()));
        clearFields();
    }

    @Override
    protected Parsed parse(String text) {
        return SpellParser.parse(text);
    }

    @Override
    protected void fillParsed(Parsed parsed) {
        materialText.setText(parsed.material);
    }

    @Override
    protected void clearFields() {
        level.setValue("1");
        school.setValue(null);
        time.setText("1");
        timeSpan.setValue("ACTION");
        ritual.setSelected(false);
        rangeKind.setValue("FEET");
        range.clear();
        verbal.setSelected(true);
        somatic.setSelected(true);
        material.setSelected(false);
        materialText.clear();
        materialText.setDisable(true);
        duration.clear();
        durationSpan.setValue("INSTANTANEOUS");
        concentration.setSelected(false);
        lists.select(List.of());
    }

    @Override
    protected void fill(JsonObject data) {
        level.setValue(String.valueOf(Json.integer(data, "level", 0)));
        school.setValue(Json.string(data, "school").isEmpty() ? null : Json.string(data, "school"));
        time.setText(String.valueOf(Json.integer(data, "time", 1)));
        if (!Json.string(data, "timeSpan").isEmpty()) {
            timeSpan.setValue(Json.string(data, "timeSpan"));
        }
        ritual.setSelected(Json.bool(data, "ritual"));
        int rangeValue = Json.integer(data, "range", 0);
        rangeKind.setValue(rangeValue == -1 ? "SELF" : rangeValue == 0 ? "TOUCH" : rangeValue < -1 ? "SPECIAL" : "FEET");
        range.setText(rangeValue > 0 ? String.valueOf(rangeValue) : "");
        JsonArray components = data.has("components") && data.get("components").isJsonArray() ? data.getAsJsonArray("components") : new JsonArray();
        verbal.setSelected(components.size() > 0 && components.get(0).getAsBoolean());
        somatic.setSelected(components.size() > 1 && components.get(1).getAsBoolean());
        material.setSelected(components.size() > 2 && components.get(2).getAsBoolean());
        int durationValue = Json.integer(data, "duration", 0);
        duration.setText(durationValue > 0 ? String.valueOf(durationValue) : "");
        if (!Json.string(data, "durationSpan").isEmpty()) {
            durationSpan.setValue(Json.string(data, "durationSpan"));
        }
        concentration.setSelected(Json.bool(data, "concentration"));
        lists.select(Json.strings(data, "lists"));
        materialText.setText(idField.getText().isEmpty() ? "" : text(MATERIALS, idField.getText()));
    }

    @Override
    protected void collect(JsonObject data, String id) {
        if (school.getValue() == null) {
            throw new IllegalArgumentException(translate("SCHOOL_REQUIRED"));
        }
        data.addProperty("level", Integer.parseInt(level.getValue()));
        data.addProperty("school", school.getValue());
        data.addProperty("time", ItemEditor.parse(time, 1));
        data.addProperty("timeSpan", timeSpan.getValue());
        data.addProperty("ritual", ritual.isSelected());
        data.addProperty("range", switch (rangeKind.getValue()) {
            case "SELF" -> -1;
            case "TOUCH" -> 0;
            case "SPECIAL" -> -2;
            default -> ItemEditor.required(range, "RANGE_REQUIRED");
        });
        JsonArray components = new JsonArray();
        components.add(verbal.isSelected());
        components.add(somatic.isSelected());
        components.add(material.isSelected());
        data.add("components", components);
        boolean timed = !List.of("INSTANTANEOUS", "DISPELLED", "SPECIAL").contains(durationSpan.getValue());
        data.addProperty("duration", timed ? ItemEditor.parse(duration, 1) : 0);
        data.addProperty("durationSpan", durationSpan.getValue());
        data.addProperty("concentration", concentration.isSelected());
        data.add("lists", Json.array(lists.selected()));
    }

    @Override
    protected void saveExtraTexts(String id) throws IOException {
        CustomTexts.put(MATERIALS, id, material.isSelected() ? materialText.getText() : "");
    }
}
