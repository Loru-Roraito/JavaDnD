package com.dnd.frontend.content;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dnd.content.ContentLists;
import com.dnd.content.ContentType;
import com.dnd.content.CustomContent;
import com.dnd.content.parsing.FeatParser;
import com.dnd.content.parsing.Parsed;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.NumericFields;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.google.gson.JsonObject;

import javafx.collections.FXCollections;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

/**
 * Feats (origin, general, epic boons) and fighting styles. A fighting style is saved apart
 * (it has no prerequisites or ability increases: only a description and the classes that can pick it).
 */
class FeatEditor extends ElementEditor {
    private final TooltipComboBox featType = new TooltipComboBox(FXCollections.observableArrayList(ContentLists.FEAT_TYPES), false);
    private final CheckBox repeatable = new CheckBox(translate("REPEATABLE"));
    private final TextField level = numberField();
    private final CheckBox magic = new CheckBox(translate("REQUIRES_SPELLCASTING"));
    private final List<TextField> stats = new ArrayList<>();
    private final HBox statsRow = Layouts.row();
    private final CheckList abilities = new CheckList(ContentLists.abilities());
    private final TextField max = numberField();
    private final TraitTable traits = new TraitTable(false);
    private final CheckList classes = new CheckList(ContentLists.classes());

    FeatEditor() {
        super(ContentType.FEAT);
        form.row("FEAT_TYPE", featType);
        form.row("REPEATABLE", repeatable);
        form.row("MINIMUM_LEVEL", level);
        for (String ability : ContentLists.abilities()) {
            TextField stat = numberField();
            stat.setPrefColumnCount(2);
            stats.add(stat);
            statsRow.getChildren().addAll(new Label(translate(ability).substring(0, Math.min(3, translate(ability).length()))), stat);
        }
        form.row("MINIMUM_SCORES", statsRow);
        form.row("SPELLCASTING", magic);
        form.row("ABILITY_SCORE_INCREASE", abilities);
        form.row("MAX_INCREASE", max);
        form.row("CLASSES", classes);
        addDescriptionRow();
        form.row("FEATURES", traits);
        featType.valueProperty().addListener((_, _, _) -> updateVisibility());
        CustomContent.addListener(() -> classes.setItems(ContentLists.classes()));
        clearFields();
    }

    @Override
    protected List<String> listIds(String parent) {
        List<String> ids = new ArrayList<>(CustomContent.ids(ContentType.FEAT, null));
        ids.addAll(CustomContent.ids(ContentType.FIGHTING_STYLE, null));
        return ids;
    }

    @Override
    protected ContentType typeOf(String id) {
        return id.startsWith(ContentType.FIGHTING_STYLE.prefix()) ? ContentType.FIGHTING_STYLE : ContentType.FEAT;
    }

    @Override
    protected ContentType saveType() {
        return isFightingStyle() ? ContentType.FIGHTING_STYLE : ContentType.FEAT;
    }

    private boolean isFightingStyle() {
        return "FIGHTING_STYLE".equals(featType.getValue());
    }

    @Override
    protected Parsed parse(String text) {
        return FeatParser.parse(text);
    }

    @Override
    protected void clearFields() {
        featType.setValue("ORIGIN");
        repeatable.setSelected(false);
        level.clear();
        magic.setSelected(false);
        stats.forEach(TextField::clear);
        abilities.select(List.of());
        max.clear();
        traits.clear();
        classes.select(List.of());
        updateVisibility();
    }

    @Override
    protected void fill(JsonObject data) {
        String type = Json.string(data, "type");
        if (data.has("classes") && !data.has("traits")) {
            type = "FIGHTING_STYLE";
        }
        featType.setValue(type.isEmpty() ? "NONE" : type);
        repeatable.setSelected(Json.bool(data, "repeatable"));
        int levelValue = Json.integer(data, "level", 0);
        level.setText(levelValue > 0 ? String.valueOf(levelValue) : "");
        magic.setSelected(Json.bool(data, "magic"));
        int[] statValues = Json.ints(data, "stats");
        for (int i = 0; i < stats.size(); i++) {
            stats.get(i).setText(statValues != null && i < statValues.length && statValues[i] > 0 ? String.valueOf(statValues[i]) : "");
        }
        abilities.select(Json.strings(data, "abilities"));
        int maxValue = Json.integer(data, "max", 0);
        max.setText(maxValue > 0 ? String.valueOf(maxValue) : "");
        classes.select(Json.strings(data, "classes"));
        Map<String, Integer> traitLevels = new LinkedHashMap<>();
        Json.strings(data, "traits").forEach(key -> traitLevels.put(key, 0));
        traits.load(traitLevels);
        updateVisibility();
    }

    @Override
    protected void fillParsed(Parsed parsed) {
        traits.load(parsed.traits);
    }

    @Override
    protected void collect(JsonObject data, String id) throws IOException {
        if (isFightingStyle()) {
            for (String key : List.copyOf(data.keySet())) {
                data.remove(key);
            }
            data.add("classes", Json.array(classes.selected()));
            return;
        }
        data.remove("classes");
        data.addProperty("type", "NONE".equals(featType.getValue()) ? "" : featType.getValue());
        data.addProperty("repeatable", repeatable.isSelected());
        data.add("abilities", Json.array(abilities.selected()));
        int maxValue = ItemEditor.parse(max, abilities.selected().isEmpty() ? 0 : 1);
        Json.putNonZero(data, "max", maxValue);
        Json.putNonZero(data, "level", ItemEditor.parse(level, 0));
        int[] statValues = new int[stats.size()];
        boolean anyStat = false;
        for (int i = 0; i < stats.size(); i++) {
            statValues[i] = ItemEditor.parse(stats.get(i), 0);
            anyStat |= statValues[i] > 0;
        }
        if (anyStat || data.has("stats") || !abilities.selected().isEmpty()) {
            data.add("stats", Json.array(statValues));
        }
        if (magic.isSelected()) {
            data.addProperty("magic", true);
        } else {
            data.remove("magic");
        }
        Map<String, Integer> saved = traits.save(CustomContent.baseName(ContentType.FEAT, id));
        data.add("traits", Json.array(saved.keySet()));
    }

    @Override
    protected void rebase(String oldBase, String newBase) {
        traits.rebase(oldBase, newBase);
    }

    private void updateVisibility() {
        boolean style = isFightingStyle();
        for (javafx.scene.Node node : List.of(repeatable, level, statsRow, magic, abilities, max, traits)) {
            form.setRowVisible(node, !style);
        }
        form.setRowVisible(classes, style);
    }

    private static TextField numberField() {
        TextField field = new TextField();
        field.setTextFormatter(NumericFields.digits(2));
        field.setPrefColumnCount(3);
        return field;
    }
}
