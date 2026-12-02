package com.dnd.frontend.content;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dnd.content.ContentLists;
import com.dnd.content.ContentType;
import com.dnd.content.CustomContent;
import com.dnd.content.parsing.Parsed;
import com.dnd.content.parsing.SpeciesParser;
import com.dnd.frontend.NumericFields;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.google.gson.JsonObject;

import javafx.collections.FXCollections;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/** Species: creature type, size, speed, darkvision and traits. Lineages have their own section. */
class SpeciesEditor extends ElementEditor {
    private final TooltipComboBox creatureType = new TooltipComboBox(FXCollections.observableArrayList(ContentLists.CREATURE_TYPES));
    private final CheckList sizes = new CheckList(ContentLists.SIZES);
    private final TextField speed = numberField();
    private final TextField darkvision = numberField();
    private final TraitTable traits = new TraitTable(true);
    private final Label lineages = new Label();
    private final List<Parsed.Lineage> parsedLineages = new ArrayList<>();

    SpeciesEditor() {
        super(ContentType.SPECIES);
        form.row("CREATURE_TYPE", creatureType);
        form.row("SIZE", sizes);
        form.row("SPEED", speed);
        form.row("DARKVISION", darkvision);
        lineages.setWrapText(true);
        form.row("LINEAGES", lineages);
        addDescriptionRow();
        form.row("FEATURES", traits);
        speed.setPromptText("30");
        clearFields();
    }

    @Override
    protected Parsed parse(String text) {
        return SpeciesParser.parse(text);
    }

    @Override
    protected void clearFields() {
        creatureType.setValue("HUMANOID");
        sizes.select(List.of("MEDIUM"));
        speed.clear();
        darkvision.clear();
        traits.clear();
        parsedLineages.clear();
        showLineages(new JsonObject());
    }

    @Override
    protected void fill(JsonObject data) {
        if (!Json.string(data, "type").isEmpty()) {
            creatureType.setValue(Json.string(data, "type"));
        }
        sizes.select(Json.strings(data, "size"));
        int speedValue = Json.integer(data, "speed", 0);
        speed.setText(speedValue > 0 ? String.valueOf(speedValue) : "");
        int darkvisionValue = Json.integer(data, "darkvision", 0);
        darkvision.setText(darkvisionValue > 0 ? String.valueOf(darkvisionValue) : "");
        traits.load(levels(Json.object(data, "traits")));
        showLineages(data);
    }

    @Override
    protected void fillParsed(Parsed parsed) {
        traits.load(parsed.traits);
        parsedLineages.clear();
        parsedLineages.addAll(parsed.lineages);
        showLineages(loadedData);
    }

    private void showLineages(JsonObject data) {
        List<String> names = new ArrayList<>();
        for (String id : Json.object(data, "lineages").keySet()) {
            names.add(CustomContent.name(id).isEmpty() ? id : CustomContent.name(id));
        }
        for (Parsed.Lineage lineage : parsedLineages) {
            names.add(lineage.name() + " (" + translate("NEW") + ")");
        }
        lineages.setText(names.isEmpty() ? translate("NO_LINEAGES") : String.join(", ", names) + "\n" + translate("LINEAGES_HINT"));
    }

    @Override
    protected void collect(JsonObject data, String id) throws IOException {
        data.addProperty("type", creatureType.getValue() == null ? "HUMANOID" : creatureType.getValue());
        List<String> sizeValues = sizes.selected();
        data.add("size", Json.array(sizeValues.isEmpty() ? List.of("MEDIUM") : sizeValues));
        Json.putNonZero(data, "speed", ItemEditor.parse(speed, 0));
        Json.putNonZero(data, "darkvision", ItemEditor.parse(darkvision, 0));
        String base = CustomContent.baseName(ContentType.SPECIES, id);
        data.add("traits", toObject(traits.save(base)));

        // Lineages read from a pasted table
        if (!parsedLineages.isEmpty()) {
            JsonObject lineageData = Json.object(data, "lineages");
            for (Parsed.Lineage lineage : parsedLineages) {
                String lineageBase = CustomContent.normalize(lineage.name())
                    .replaceAll("(^|_)" + base + "(_|$)", "$1").replaceAll("^_+|_+$", "");
                if (lineageBase.isEmpty()) {
                    lineageBase = CustomContent.normalize(lineage.name());
                }
                String lineageId = ContentType.LINEAGE.prefix() + base + "_" + lineageBase;
                Map<String, Integer> lineageTraits = new LinkedHashMap<>();
                for (Parsed.Trait trait : lineage.traits()) {
                    String suffix = trait.level() > 0 ? String.valueOf(trait.level()) : CustomContent.normalize(trait.name());
                    String traitId = base + "_" + lineageBase + "_" + suffix;
                    CustomContent.saveTrait(traitId, trait.name(), trait.text());
                    lineageTraits.put(traitId, trait.level());
                }
                JsonObject lineageJson = new JsonObject();
                lineageJson.add("traits", toObject(lineageTraits));
                lineageData.add(lineageId, lineageJson);
                newNames.put(lineageId, lineage.name());
            }
            data.add("lineages", lineageData);
            parsedLineages.clear();
        }
    }

    @Override
    protected void rebase(String oldBase, String newBase) {
        traits.rebase(oldBase, newBase);
    }

    static Map<String, Integer> levels(JsonObject traits) {
        Map<String, Integer> levels = new LinkedHashMap<>();
        for (String key : traits.keySet()) {
            levels.put(key, traits.get(key).isJsonPrimitive() ? traits.get(key).getAsInt() : 0);
        }
        return levels;
    }

    static JsonObject toObject(Map<String, Integer> levels) {
        JsonObject object = new JsonObject();
        levels.forEach(object::addProperty);
        return object;
    }

    static TextField numberField() {
        TextField field = new TextField();
        field.setTextFormatter(NumericFields.digits(4));
        field.setPrefColumnCount(5);
        return field;
    }
}
