package com.dnd.frontend.content;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.dnd.content.ContentLists;
import com.dnd.content.ContentType;
import com.dnd.content.CustomContent;
import com.dnd.content.parsing.Parsed;
import com.dnd.content.parsing.WebText;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.google.gson.JsonObject;

import javafx.collections.FXCollections;

/**
 * Features (traits) on their own: name and description, plus the optional numbers the app tracks
 * (charges per level, a die or bonus per level, what rests give back). Features are usually created
 * with their class, species or feat; this section edits them one by one.
 */
class FeatureEditor extends ElementEditor {
    private static final List<String> RESTS = List.of("REST_NONE", "REST_ALL", "1", "2", "3", "4", "5");

    private final LevelValues charges = new LevelValues();
    private final TooltipComboBox chargeAbility;
    private final LevelValues damages = new LevelValues();
    private final TooltipComboBox shortRest = new TooltipComboBox(FXCollections.observableArrayList(RESTS), false);
    private final TooltipComboBox longRest = new TooltipComboBox(FXCollections.observableArrayList(RESTS), false);

    FeatureEditor() {
        super(ContentType.TRAIT);
        List<String> abilities = new ArrayList<>(List.of("NONE"));
        abilities.addAll(ContentLists.abilities());
        chargeAbility = new TooltipComboBox(FXCollections.observableArrayList(abilities), false);
        addDescriptionRow();
        descriptionArea.setPrefRowCount(8);
        form.section("FEATURE_NUMBERS");
        form.row("CHARGES_PER_LEVEL", charges);
        form.row("CHARGES_FROM_ABILITY", chargeAbility);
        form.row("DAMAGE_PER_LEVEL", damages);
        form.row("SHORT_REST_RECOVERY", shortRest);
        form.row("LONG_REST_RECOVERY", longRest);
        clearFields();
    }

    @Override
    protected JsonObject read(String id, String parent) {
        JsonObject data = CustomContent.get(ContentType.TRAIT, null, id);
        return data != null ? data : new JsonObject(); // most features only have texts
    }

    @Override
    protected JsonObject dataToSave(JsonObject data) {
        return data.size() == 0 ? null : data;
    }

    /** A pasted feature: "Name. Text", or the name on the first line and the text below. */
    @Override
    protected Parsed parse(String text) {
        Parsed parsed = new Parsed();
        List<String> lines = new WebText(text).lines();
        if (lines.isEmpty()) {
            return parsed;
        }
        String[] titled = WebText.titledParagraph(lines.get(0));
        List<String> rest = new ArrayList<>(lines.subList(1, lines.size()));
        if (titled != null) {
            parsed.name = titled[0];
            rest.add(0, titled[1]);
        } else {
            parsed.name = lines.get(0).strip().replaceFirst("(?i)^Level\\s+\\d+\\s*:\\s*", "");
        }
        parsed.description = String.join("\n", rest).strip();
        return parsed;
    }

    @Override
    protected void clearFields() {
        charges.clear();
        chargeAbility.setValue("NONE");
        damages.clear();
        shortRest.setValue("REST_NONE");
        longRest.setValue("REST_ALL");
    }

    @Override
    protected void fill(JsonObject data) {
        charges.setValues(withoutLevelZero(Json.ints(data, "charges")));
        String ability = Json.string(data, "chargeAbility");
        chargeAbility.setValue(ability.isEmpty() ? "NONE" : ability);
        damages.setValues(withoutLevelZero(Json.ints(data, "damages")));
        shortRest.setValue(rest(Json.integer(data, "short_rest", 0)));
        longRest.setValue(rest(Json.integer(data, "long_rest", data.size() == 0 ? -1 : 0)));
    }

    @Override
    protected void collect(JsonObject data, String id) {
        int[] chargeValues = charges.getValues();
        Json.putInts(data, "charges", chargeValues == null ? null : withLevelZero(chargeValues));
        String ability = chargeAbility.getValue();
        Json.putText(data, "chargeAbility", "NONE".equals(ability) ? "" : ability);
        int[] damageValues = damages.getValues();
        Json.putInts(data, "damages", damageValues == null ? null : withLevelZero(damageValues));
        boolean hasCharges = data.has("charges") || data.has("chargeAbility");
        if (hasCharges) {
            Json.putNonZero(data, "short_rest", restValue(shortRest.getValue()));
            Json.putNonZero(data, "long_rest", restValue(longRest.getValue()));
        } else {
            data.remove("short_rest");
            data.remove("long_rest");
        }
    }

    /** The data has one value per level from 0 (index = level); the field shows levels 1-20. */
    private static int[] withoutLevelZero(int[] values) {
        return values == null || values.length < 2 ? null : Arrays.copyOfRange(values, 1, Math.min(values.length, 21));
    }

    private static int[] withLevelZero(int[] values) {
        int[] result = new int[values.length + 1];
        System.arraycopy(values, 0, result, 1, values.length);
        return result;
    }

    private static String rest(int value) {
        return value == -1 ? "REST_ALL" : value <= 0 ? "REST_NONE" : String.valueOf(Math.min(value, 5));
    }

    private static int restValue(String choice) {
        return switch (choice) {
            case "REST_ALL" -> -1;
            case "REST_NONE" -> 0;
            default -> Integer.parseInt(choice);
        };
    }
}
