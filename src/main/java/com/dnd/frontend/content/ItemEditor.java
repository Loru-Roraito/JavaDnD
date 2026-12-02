package com.dnd.frontend.content;

import java.util.ArrayList;
import java.util.List;

import com.dnd.backend.GroupManager;
import com.dnd.content.ContentLists;
import com.dnd.content.ContentType;
import com.dnd.content.parsing.ItemParser;
import com.dnd.content.parsing.Parsed;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.NumericFields;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.google.gson.JsonObject;

import javafx.collections.FXCollections;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.HBox;

/** Items: plain items, weapons, armor, shields, tools and ammunition. */
class ItemEditor extends ElementEditor {
    private static final List<String> ITEM_TYPES = List.of("ITEM", "WEAPON", "ARMOR", "SHIELD", "TOOL", "AMMO");

    private final TooltipComboBox itemType = new TooltipComboBox(FXCollections.observableArrayList(ITEM_TYPES), false);
    private final TextField weight = decimalField();
    private final TextField cost = number();
    private final TooltipComboBox currency = new TooltipComboBox(FXCollections.observableArrayList(ContentLists.money()), false);

    // Weapons
    private final TextField hits = number();
    private final TextField damage = number();
    private final CheckList damageTypes = new CheckList(strings("weapon_attributes"));
    private final CheckList properties = new CheckList(strings("weapon_properties"));
    private final TooltipComboBox category = new TooltipComboBox(FXCollections.observableArrayList("SIMPLE_WEAPONS", "MARTIAL_WEAPONS"), false);
    private final TooltipComboBox reach = new TooltipComboBox(FXCollections.observableArrayList("MELEE", "RANGED"), false);
    private final TooltipComboBox mastery = new TooltipComboBox(FXCollections.observableArrayList(withNone(strings("weapon_masteries"))));
    private final TextField versatileHits = number();
    private final TextField versatileDamage = number();
    private final TextField shortRange = number();
    private final TextField longRange = number();
    private final KeyField ammo = new KeyField("AMMUNITION", ContentLists::ammunition, "");

    // Armor and shields
    private final TextField armorClass = number();
    private final TooltipComboBox dexterityMode = new TooltipComboBox(FXCollections.observableArrayList("FULL_BONUS", "LIMITED_BONUS", "NO_BONUS"), false);
    private final TextField dexterityLimit = number();
    private final TextField strength = number();
    private final CheckBox stealth = new CheckBox(translate("STEALTH_DISADVANTAGE"));
    private final TooltipComboBox armorCategory = new TooltipComboBox(FXCollections.observableArrayList(ContentLists.ARMOR_CATEGORIES.subList(0, 3)), false);

    // Tools
    private final TooltipComboBox toolAbility = new TooltipComboBox(FXCollections.observableArrayList(ContentLists.abilities()), false);
    private final EntryList craft = new EntryList(ContentLists::equipment, "ITEM_");

    private final HBox damageRow;
    private final HBox versatileRow;
    private final HBox rangeRow;
    private final HBox armorClassRow;
    private final HBox weaponKindRow;

    ItemEditor() {
        super(ContentType.ITEM);
        form.row("ITEM_TYPE", itemType);
        HBox costRow = Layouts.row();
        costRow.getChildren().addAll(cost, currency);
        form.row("ITEM_COST", costRow);
        HBox weightRow = Layouts.row();
        weightRow.getChildren().addAll(weight, new Label("lb"));
        form.row("ITEM_WEIGHT", weightRow);

        damageRow = Layouts.row();
        damageRow.getChildren().addAll(hits, new Label("d"), damage);
        form.row("HIT_DAMAGE", damageRow);
        form.row("DAMAGE_TYPE", damageTypes);
        weaponKindRow = Layouts.row();
        weaponKindRow.getChildren().addAll(category, reach);
        form.row("WEAPON_TAGS", weaponKindRow);
        form.row("WEAPON_PROPERTIES", properties);
        form.row("WEAPON_MASTERY", mastery);
        versatileRow = Layouts.row();
        versatileRow.getChildren().addAll(versatileHits, new Label("d"), versatileDamage);
        form.row("VERSATILE", versatileRow);
        rangeRow = Layouts.row();
        rangeRow.getChildren().addAll(shortRange, new Label("/"), longRange, new Label("ft"));
        form.row("RANGE", rangeRow);
        form.row("AMMUNITION", ammo);

        armorClassRow = Layouts.row();
        armorClassRow.getChildren().add(armorClass);
        form.row("ARMOR_CLASS", armorClassRow);
        HBox dexterityRow = Layouts.row();
        dexterityRow.getChildren().addAll(dexterityMode, dexterityLimit);
        form.row("DEXTERITY", dexterityRow);
        form.row("STRENGTH_REQUIREMENT", strength);
        form.row("STEALTH", stealth);
        form.row("ARMOR_CATEGORY", armorCategory);

        form.row("ABILITY", toolAbility);
        form.row("CRAFT", craft);
        addDescriptionRow();

        dexterityLimit.setPromptText(translate("DEXTERITY_BONUS_LIMIT"));
        weight.setPromptText("0");
        cost.setPromptText("0");
        itemType.valueProperty().addListener((_, _, _) -> updateVisibility());
        properties.setOnChange(this::updateVisibility);
        reach.valueProperty().addListener((_, _, _) -> updateVisibility());
        dexterityMode.valueProperty().addListener((_, _, _) -> updateVisibility());
        clearFields();
    }

    @Override
    protected Parsed parse(String text) {
        return ItemParser.parse(text);
    }

    @Override
    protected void clearFields() {
        itemType.setValue("ITEM");
        for (TextField field : List.of(weight, cost, hits, damage, versatileHits, versatileDamage, shortRange, longRange,
                armorClass, dexterityLimit, strength)) {
            field.clear();
        }
        currency.setValue("GOLD");
        damageTypes.select(List.of());
        properties.select(List.of());
        category.setValue("SIMPLE_WEAPONS");
        reach.setValue("MELEE");
        mastery.setValue("NONE");
        ammo.clear();
        dexterityMode.setValue("FULL_BONUS");
        stealth.setSelected(false);
        armorCategory.setValue("LIGHT_ARMORS");
        toolAbility.setValue(ContentLists.abilities().get(0));
        craft.clear();
        updateVisibility();
    }

    @Override
    protected void fill(JsonObject data) {
        String type = Json.string(data, "type");
        List<String> tags = Json.strings(data, "tags");
        if (type.equals("ARMOR") && tags.contains("SHIELDS")) {
            type = "SHIELD";
        }
        itemType.setValue(ITEM_TYPES.contains(type) ? type : "ITEM");
        cost.setText(String.valueOf(Json.integer(data, "cost", 0)));
        if (!Json.string(data, "currency").isEmpty()) {
            currency.setValue(Json.string(data, "currency"));
        }
        double weightValue = Json.decimal(data, "weight");
        weight.setText(weightValue == Math.rint(weightValue) ? String.valueOf((long) weightValue) : String.valueOf(weightValue));

        setNumber(hits, data, "hits");
        setNumber(damage, data, "damage");
        damageTypes.select(Json.strings(data, "attributes"));
        properties.select(Json.strings(data, "properties"));
        category.setValue(tags.contains("MARTIAL_WEAPONS") ? "MARTIAL_WEAPONS" : "SIMPLE_WEAPONS");
        reach.setValue(tags.contains("RANGED") ? "RANGED" : "MELEE");
        mastery.setValue(Json.string(data, "mastery").isEmpty() ? "NONE" : Json.string(data, "mastery"));
        setNumber(versatileHits, data, "versatileHits");
        setNumber(versatileDamage, data, "versatileDamage");
        setNumber(shortRange, data, "shortRange");
        setNumber(longRange, data, "longRange");
        ammo.setKey(Json.string(data, "ammo"));

        setNumber(armorClass, data, "armorClass");
        int dexterity = Json.integer(data, "dexterity", -1);
        dexterityMode.setValue(dexterity == -1 ? "FULL_BONUS" : dexterity == 0 ? "NO_BONUS" : "LIMITED_BONUS");
        dexterityLimit.setText(dexterity > 0 ? String.valueOf(dexterity) : "");
        setNumber(strength, data, "strength");
        stealth.setSelected(Json.bool(data, "stealth"));
        for (String tag : tags) {
            if (ContentLists.ARMOR_CATEGORIES.subList(0, 3).contains(tag)) {
                armorCategory.setValue(tag);
            }
        }
        if (!Json.string(data, "ability").isEmpty()) {
            toolAbility.setValue(Json.string(data, "ability"));
        }
        craft.setEntries(Json.strings(data, "craft"));
        updateVisibility();
    }

    @Override
    protected void collect(JsonObject data, String id) {
        String type = itemType.getValue();
        data.addProperty("type", type.equals("SHIELD") ? "ARMOR" : type);
        data.addProperty("cost", parse(cost, 0));
        data.addProperty("currency", currency.getValue());
        double weightValue = parseDecimal(weight);
        if (weightValue == Math.rint(weightValue)) {
            data.addProperty("weight", (long) weightValue);
        } else {
            data.addProperty("weight", weightValue);
        }

        for (String key : List.of("hits", "damage", "versatileHits", "versatileDamage", "attributes", "properties", "mastery",
                "shortRange", "longRange", "ammo", "armorClass", "dexterity", "strength", "stealth", "ability", "craft")) {
            data.remove(key);
        }
        List<String> tags = new ArrayList<>();
        switch (type) {
            case "WEAPON" -> {
                data.addProperty("hits", required(hits, "WEAPON_REQUIRES_HITS_AND_DAMAGE"));
                data.addProperty("damage", required(damage, "WEAPON_REQUIRES_HITS_AND_DAMAGE"));
                data.add("attributes", Json.array(damageTypes.selected()));
                data.add("properties", Json.array(properties.selected()));
                data.addProperty("mastery", "NONE".equals(mastery.getValue()) || mastery.getValue() == null ? "" : mastery.getValue());
                if (properties.isSelected("VERSATILE")) {
                    data.addProperty("versatileHits", required(versatileHits, "VERSATILE_REQUIRES_2HAND_DAMAGE"));
                    data.addProperty("versatileDamage", required(versatileDamage, "VERSATILE_REQUIRES_2HAND_DAMAGE"));
                }
                if (needsRange()) {
                    data.addProperty("shortRange", required(shortRange, "RANGED_WEAPONS_REQUIRE_RANGE"));
                    data.addProperty("longRange", required(longRange, "RANGED_WEAPONS_REQUIRE_RANGE"));
                }
                if (properties.isSelected("AMMUNITION")) {
                    String ammoId = ammo.getKey();
                    if (ammoId.isEmpty()) {
                        throw new IllegalArgumentException(translate("AMMUNITION_REQUIRED"));
                    }
                    if (ammo.isNew()) {
                        newNames.put(ammoId, ammo.getText().strip());
                    }
                    data.addProperty("ammo", ammoId);
                }
                tags.add(category.getValue());
                tags.add(reach.getValue());
            }
            case "ARMOR" -> {
                data.addProperty("armorClass", required(armorClass, "ARMOR_REQUIRES_ARMOR_CLASS"));
                data.addProperty("dexterity", switch (dexterityMode.getValue()) {
                    case "NO_BONUS" -> 0;
                    case "LIMITED_BONUS" -> required(dexterityLimit, "DEXTERITY_BONUS_LIMIT_REQUIRED");
                    default -> -1;
                });
                data.addProperty("strength", parse(strength, 0));
                data.addProperty("stealth", stealth.isSelected());
                tags.add(armorCategory.getValue());
            }
            case "SHIELD" -> {
                data.addProperty("armorClass", required(armorClass, "SHIELD_REQUIRES_ARMOR_CLASS"));
                tags.add("SHIELDS");
            }
            case "TOOL" -> {
                data.addProperty("ability", toolAbility.getValue());
                data.add("craft", Json.array(craft.getEntries()));
                newNames.putAll(craft.getNewNames());
            }
            default -> { }
        }
        data.add("tags", Json.array(tags));
    }

    private boolean needsRange() {
        return "RANGED".equals(reach.getValue()) || properties.isSelected("THROWN");
    }

    private void updateVisibility() {
        String type = itemType.getValue() == null ? "ITEM" : itemType.getValue();
        boolean weapon = type.equals("WEAPON");
        boolean armor = type.equals("ARMOR");
        for (javafx.scene.Node node : List.of(damageRow, damageTypes, weaponKindRow, properties, mastery)) {
            form.setRowVisible(node, weapon);
        }
        form.setRowVisible(versatileRow, weapon && properties.isSelected("VERSATILE"));
        form.setRowVisible(rangeRow, weapon && needsRange());
        form.setRowVisible(ammo, weapon && properties.isSelected("AMMUNITION"));
        form.setRowVisible(armorClassRow, armor || type.equals("SHIELD"));
        for (javafx.scene.Node node : List.of(dexterityMode.getParent(), strength, stealth, armorCategory)) {
            form.setRowVisible(node, armor);
        }
        boolean limited = "LIMITED_BONUS".equals(dexterityMode.getValue());
        dexterityLimit.setVisible(limited);
        dexterityLimit.setManaged(limited);
        form.setRowVisible(toolAbility, type.equals("TOOL"));
        form.setRowVisible(craft, type.equals("TOOL"));
    }

    // --- Helpers ---

    private static List<String> strings(String key) {
        return List.of(GroupManager.getInstance().getStrings(key));
    }

    private static List<String> withNone(List<String> values) {
        List<String> result = new ArrayList<>(List.of("NONE"));
        result.addAll(values);
        return result;
    }

    private static TextField number() {
        TextField field = new TextField();
        field.setTextFormatter(NumericFields.digits());
        field.setPrefColumnCount(5);
        return field;
    }

    private static TextField decimalField() {
        TextField field = new TextField();
        field.setTextFormatter(new TextFormatter<String>(change ->
            change.getControlNewText().matches("\\d{0,5}([.,]\\d{0,3})?") ? change : null));
        field.setPrefColumnCount(5);
        return field;
    }

    private static void setNumber(TextField field, JsonObject data, String key) {
        int value = Json.integer(data, key, 0);
        field.setText(value > 0 ? String.valueOf(value) : "");
    }

    static int parse(TextField field, int defaultValue) {
        String text = field.getText().strip();
        return text.isEmpty() ? defaultValue : Integer.parseInt(text);
    }

    private static double parseDecimal(TextField field) {
        String text = field.getText().strip().replace(',', '.');
        return text.isEmpty() || text.equals(".") ? 0 : Double.parseDouble(text);
    }

    /** The number in the field; if it's empty, an error with that message. */
    static int required(TextField field, String messageKey) {
        String text = field.getText().strip();
        if (text.isEmpty()) {
            throw new IllegalArgumentException(translate(messageKey));
        }
        return Integer.parseInt(text);
    }
}
