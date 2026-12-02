package com.dnd.frontend.tabs;

import java.io.IOException;
import java.util.List;
import java.util.function.UnaryOperator;

import com.dnd.backend.CustomItemWriter;
import com.dnd.backend.CustomBackgroundWriter;
import com.dnd.backend.GroupManager;
import com.dnd.backend.ItemManager;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.NumericFields;
import com.dnd.frontend.ViewModel;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tooltip.SuggestionTextField;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.dnd.frontend.tooltip.TooltipLabel;
import com.dnd.frontend.tooltip.TooltipListView;
import com.dnd.utils.items.ItemEntry;
import com.dnd.utils.observables.CustomObservableList;

import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class ExtraTab extends Tab{
    public ExtraTab(ViewModel character, TabPane mainTabPane){
        setText(getTranslation("EXTRA"));
        GridPane gridPane = new GridPane();
        gridPane.getStyleClass().add("grid-pane");
        
        VBox parametersBox = new VBox(5);
        TooltipLabel heightLabel = new TooltipLabel(getTranslation("HEIGHT"), mainTabPane);
        parametersBox.getChildren().add(heightLabel); // Add the label to the VBox

        // This doesn't work with feet. Could be changed. Or you could use real measurement units.
        TextField height = new TextField();

        // TextFormatter to allow only numbers with up to 2 decimal digits, not starting with '.'
        UnaryOperator<TextFormatter.Change> filter = change -> {
            String newText = change.getControlNewText();
            // Regex: optional digits, optional (dot and up to 2 digits), but not starting with dot
            if (newText.matches("^\\d+(\\.\\d{0,2})?$") || newText.isEmpty()) { // Allow empty input or it won't allow to delete the first digit
                return change;
            }
            return null;
        };
        height.setTextFormatter(new TextFormatter<>(filter));

        parametersBox.getChildren().add(height);
        height.textProperty().bindBidirectional(character.getHeight());
        
        TooltipLabel weightLabel = new TooltipLabel(getTranslation("WEIGHT"), mainTabPane);
        parametersBox.getChildren().add(weightLabel);

        TextField weight = new TextField();
        weight.setTextFormatter(new TextFormatter<>(filter));

        parametersBox.getChildren().add(weight);
        weight.textProperty().bindBidirectional(character.getWeight());

        TooltipLabel type = new TooltipLabel("", mainTabPane);
        parametersBox.getChildren().add(type);
        type.textProperty().bind(
            Bindings.createStringBinding(
                () -> {
                    String value = getTranslation(character.getCreatureType().get());
                    return getTranslation("CREATURE_TYPE") + ": " + value;
                },
                character.getCreatureType()
            )
        );
        Runnable updateTypeVisibility = () -> {
            String value = character.getCreatureType().get();
            boolean hasType = (value != null && !value.isEmpty());
            type.setVisible(hasType);
            type.setManaged(hasType);
        };
        character.getCreatureType().addListener((_, _, _) -> {
            updateTypeVisibility.run();
        });
        updateTypeVisibility.run();

        TitledPane customValues = new TitledPane();
        customValues.setText(getTranslation("CUSTOM_VALUES"));
        // Stacked in one column: in separate grid rows the tall panels on the right stretch the rows
        // and push the custom values far down
        VBox leftColumn = new VBox(8, parametersBox, customValues);
        gridPane.add(leftColumn, 0, 0, 1, 2);
        GridPane customGrid = new GridPane();
        customGrid.getStyleClass().add("grid-pane");
        customValues.setContent(customGrid);

        TooltipLabel hpLabel = new TooltipLabel(getTranslation("HIT_POINTS_BONUS") + ": ", getTranslation("HIT_POINTS_BONUS"), mainTabPane);
        TextField hpField = new TextField();
        NumericFields.bind(hpField, character.getCustomHealth(), 4);

        HBox hpBox = Layouts.row();
        hpBox.getChildren().add(hpLabel);
        hpBox.getChildren().add(hpField);
        customGrid.add(hpBox, 0, 0, 3 ,1);

        TooltipLabel customArmorClassLabel = new TooltipLabel(getTranslation("ARMOR_CLASS") + ": ", getTranslation("ARMOR_CLASS"), mainTabPane);
        TextField customArmorClassField = new TextField();
        NumericFields.bind(customArmorClassField, character.getCustomAC(), 2);

        HBox customArmorClassBox = Layouts.row();
        customArmorClassBox.getChildren().add(customArmorClassLabel);
        customArmorClassBox.getChildren().add(customArmorClassField);
        customGrid.add(customArmorClassBox, 0, 1, 3 ,1);

        for (int i = 0; i < character.getSkillNames().length; i++) {
            int index = i;
            String skillName = character.getSkillNames()[index];
            Label skillLabel = new Label(getTranslation(skillName));
            CheckBox expertise = new CheckBox();
            CheckBox skillCheckbox = new CheckBox();
            expertise.selectedProperty().bindBidirectional(character.getCustomExpertise(index));
            skillCheckbox.selectedProperty().bindBidirectional(character.getCustomSkill(index));
            customGrid.add(skillLabel, 2, index + 2);
            customGrid.add(skillCheckbox, 1, index + 2);
            customGrid.add(expertise, 0, index + 2);

            Runnable updateExpertiseVisibility = () -> {
                boolean isProficient = character.getSkillProficiency(index).get();
                expertise.setVisible(isProficient);
                expertise.setManaged(isProficient);
            };
            character.getSkillProficiency(index).addListener(_ -> updateExpertiseVisibility.run());
            updateExpertiseVisibility.run();
        } 

        TitledPane customItemsPane = new TitledPane();
        customItemsPane.setText(getTranslation("CUSTOM_ITEMS"));
        gridPane.add(customItemsPane, 1, 0, 1, 2);
        VBox itemBox = new VBox(5);
        customItemsPane.setContent(itemBox);

        ObservableList<String> itemTypes = FXCollections.observableArrayList("ITEM", "WEAPON", "ARMOR", "SHIELD", "TOOL");
        TooltipComboBox itemType = new TooltipComboBox(itemTypes, mainTabPane);
        itemType.setValue("ITEM");
        itemBox.getChildren().add(itemType);

        TextField itemName = new TextField();
        itemName.setPromptText(getTranslation("ITEM_NAME"));
        itemBox.getChildren().add(itemName);

        HBox itemWeightBox = Layouts.row();

        TextField itemWeight = new TextField();
        itemWeight.setPromptText(getTranslation("ITEM_WEIGHT"));
        itemWeight.setTextFormatter(NumericFields.digits());
        Label itemWeightUnitLabel = new Label(" lbs");
        itemWeightBox.getChildren().addAll(itemWeight, itemWeightUnitLabel);
        itemBox.getChildren().add(itemWeightBox);

        HBox costBox = Layouts.row();

        TextField itemCost = new TextField();
        itemCost.setPromptText(getTranslation("ITEM_COST"));
        itemCost.setTextFormatter(NumericFields.digits());

        Label itemCostUnitLabel = new Label(" " + getTranslation("ITEM_COST_UNIT") + ": ");
        TooltipComboBox itemCostUnit = new TooltipComboBox(FXCollections.observableArrayList(getStrings("money")), mainTabPane);
        itemCostUnit.getSelectionModel().select(2);

        costBox.getChildren().addAll(itemCost, itemCostUnitLabel, itemCostUnit);
        itemBox.getChildren().add(costBox);

        TextArea itemDescription = new TextArea();
        itemDescription.setPromptText(getTranslation("ITEM_DESCRIPTION"));
        itemBox.getChildren().add(itemDescription);

        String[] weaponMasteries = getStrings("weapon_masteries");
        String[] weaponAttributes = getStrings("weapon_attributes");
        String[] weaponProperties = getStrings("weapon_properties");
        String[] weaponTags = getStrings("weapon_tags");
        String[] armorTags = getStrings("armor_tags");

        VBox weaponBox = new VBox(5);

        HBox damageBox = Layouts.row();
        TextField hits = new TextField();
        hits.setPromptText(getTranslation("NUMBER_OF_HITS"));
        hits.setTextFormatter(NumericFields.digits());
        Label d = new Label(" D ");
        TextField damage = new TextField();
        damage.setPromptText(getTranslation("HIT_DAMAGE"));
        damage.setTextFormatter(NumericFields.digits());
        damageBox.getChildren().addAll(hits, d, damage);
        weaponBox.getChildren().add(damageBox);

        Label attributesLabel = new Label(getTranslation("WEAPON_ATTRIBUTES") + " (" + getTranslation("HOLD_MESSAGE") + ")");
        TooltipListView attributesList = new TooltipListView(FXCollections.observableArrayList(weaponAttributes), mainTabPane);
        configListView(attributesList);
        weaponBox.getChildren().addAll(attributesLabel, attributesList);

        Label propertiesLabel = new Label(getTranslation("WEAPON_PROPERTIES") + " (" + getTranslation("HOLD_MESSAGE") + ")");
        TooltipListView propertiesList = new TooltipListView(FXCollections.observableArrayList(weaponProperties), mainTabPane);
        configListView(propertiesList);
        weaponBox.getChildren().addAll(propertiesLabel, propertiesList);

        Label tagsLabel = new Label(getTranslation("WEAPON_TAGS") + " (" + getTranslation("HOLD_MESSAGE") + ")");
        TooltipListView weaponTagsList = new TooltipListView(FXCollections.observableArrayList(weaponTags), mainTabPane);
        configListView(weaponTagsList);
        weaponBox.getChildren().addAll(tagsLabel, weaponTagsList);

        Label masteryLabel = new Label(getTranslation("WEAPON_MASTERY"));
        ObservableList<String> masteriesList = FXCollections.observableArrayList();
        for (String mastery : weaponMasteries) {
            masteriesList.add(getTranslation(mastery));
        }
        TooltipComboBox masteryComboBox = new TooltipComboBox(masteriesList, mainTabPane);
        masteryComboBox.getSelectionModel().selectFirst();
        weaponBox.getChildren().addAll(masteryLabel, masteryComboBox);

        HBox rangeBox = Layouts.row();
        TextField shortRange = new TextField();
        shortRange.setPromptText(getTranslation("SHORT_RANGE"));
        shortRange.setTextFormatter(NumericFields.digits());
        TextField longRange = new TextField();
        longRange.setPromptText(getTranslation("LONG_RANGE"));
        longRange.setTextFormatter(NumericFields.digits());
        rangeBox.getChildren().addAll(shortRange, longRange);
        weaponBox.getChildren().add(rangeBox);

        ComboBox<String> ammoComboBox = new ComboBox<>(FXCollections.observableArrayList(getAmmos()));
        ammoComboBox.getSelectionModel().selectFirst();
        weaponBox.getChildren().add(ammoComboBox);

        HBox versatileDamageBox = Layouts.row();
        TextField versatileHits = new TextField();
        versatileHits.setPromptText(getTranslation("NUMBER_OF_HITS"));
        versatileHits.setTextFormatter(NumericFields.digits());
        Label vd = new Label(" D ");
        TextField versatileDamage = new TextField();
        versatileDamage.setPromptText(getTranslation("HIT_DAMAGE"));
        versatileDamage.setTextFormatter(NumericFields.digits());
        versatileDamageBox.getChildren().addAll(versatileHits, vd, versatileDamage);
        weaponBox.getChildren().add(versatileDamageBox);

        Runnable updateWeaponConditionalFields = () -> {
            List<String> selectedProperties = propertiesList.getSelectionModel().getSelectedItems();

            boolean requiresAmmo = selectedProperties.contains("AMMUNITION");
            ammoComboBox.setVisible(requiresAmmo);
            ammoComboBox.setManaged(requiresAmmo);
            if (!requiresAmmo) {
                ammoComboBox.setValue(null);
            }

            boolean requiresRange = selectedProperties.contains("RANGED") || selectedProperties.contains("THROWN");      
            rangeBox.setManaged(requiresRange);
            rangeBox.setVisible(requiresRange);
            if (!requiresRange) {
                shortRange.clear();
                longRange.clear();
            }

            boolean requiresVersatile = selectedProperties.contains("VERSATILE");
            versatileDamageBox.setVisible(requiresVersatile);
            versatileDamageBox.setManaged(requiresVersatile);
            if (!requiresVersatile) {
                versatileDamage.clear();
                versatileHits.clear();
            }
        };
        updateWeaponConditionalFields.run();
        propertiesList.getSelectionModel().getSelectedItems().addListener((javafx.collections.ListChangeListener.Change<? extends String> _) -> updateWeaponConditionalFields.run());
        weaponTagsList.getSelectionModel().getSelectedItems().addListener((javafx.collections.ListChangeListener.Change<? extends String> _) -> updateWeaponConditionalFields.run());

        // Armor-specific fields
        VBox armorBox = new VBox(5);
        TextField armorClass = new TextField();

        HBox armorClassBox = Layouts.row();
        armorClass.setPromptText(getTranslation("STARTING_ARMOR_CLASS"));
        armorClass.setTextFormatter(NumericFields.digits());
        Label acLabel = new Label(getTranslation("AC") + ": ");
        armorClassBox.getChildren().addAll(acLabel, armorClass);
        armorBox.getChildren().add(armorClassBox);

        HBox dexterityBox = Layouts.row();
        ObservableList<String> dexterityModes = FXCollections.observableArrayList("NO_BONUS", "FULL_BONUS", "LIMITED_BONUS");
        TooltipComboBox dexterityMode = new TooltipComboBox(dexterityModes, mainTabPane);
        dexterityMode.setValue(getTranslation("FULL_BONUS"));
        TextField dexterityLimit = new TextField();
        dexterityLimit.setPromptText(getTranslation("DEXTERITY_BONUS_LIMIT"));
        dexterityLimit.setTextFormatter(NumericFields.digits());
        dexterityLimit.setVisible(false);
        dexterityLimit.setManaged(false);
        dexterityBox.getChildren().addAll(dexterityMode, dexterityLimit);
        armorBox.getChildren().add(dexterityBox);

        dexterityMode.setOnAction(_ -> {
            boolean limited = "LIMITED_BONUS".equals(dexterityMode.getValue());
            dexterityLimit.setVisible(limited);
            dexterityLimit.setManaged(limited);
            if (!limited) {
                dexterityLimit.clear();
            }
        });

        HBox strengthBox = Layouts.row();
        CheckBox strengthRequirement = new CheckBox(getTranslation("STRENGTH_REQUIREMENT"));
        TextField requiredStrength = new TextField();
        requiredStrength.setPromptText(getTranslation("STRENGTH_REQUIREMENT") + " ");
        requiredStrength.setTextFormatter(NumericFields.digits());
        requiredStrength.setVisible(false);
        requiredStrength.setManaged(false);
        strengthBox.getChildren().addAll(strengthRequirement, requiredStrength);
        armorBox.getChildren().add(strengthBox);

        strengthRequirement.selectedProperty().addListener((_, _, selected) -> {
            requiredStrength.setVisible(selected);
            requiredStrength.setManaged(selected);
            if (!selected) {
                requiredStrength.clear();
            }
        });

        CheckBox stealthDisadvantage = new CheckBox(getTranslation("STEALTH_DISADVANTAGE"));
        armorBox.getChildren().add(stealthDisadvantage);

        TooltipComboBox armorTagsComboBox = new TooltipComboBox(FXCollections.observableArrayList(armorTags), mainTabPane);
        armorTagsComboBox.getSelectionModel().selectFirst();
        armorBox.getChildren().add(armorTagsComboBox);

        VBox shieldBox = new VBox(5);
        TextField shieldArmorClass = new TextField();
        shieldArmorClass.setPromptText(getTranslation("ARMOR_CLASS_BONUS"));
        shieldArmorClass.setTextFormatter(NumericFields.digits());
        shieldBox.getChildren().add(shieldArmorClass);
        shieldBox.setVisible(false);
        shieldBox.setManaged(false);

        VBox toolBox = new VBox(5);
        TooltipComboBox ability = new TooltipComboBox(FXCollections.observableArrayList(getStrings("abilities")), mainTabPane, false);
        ability.getSelectionModel().selectFirst();

        HBox utilize1 = Layouts.row();
        Label utilizeLabel1a = new Label(getTranslation("DC") + ": ");
        TextField utilizeField1a = new TextField();
        utilizeField1a.setTextFormatter(NumericFields.digits());
        Label utilizeLabel1b = new Label(getTranslation("UTILIZE") + ": ");
        TextField utilizeField1b = new TextField();
        utilize1.getChildren().addAll(utilizeLabel1a, utilizeField1a, utilizeLabel1b, utilizeField1b);

        HBox utilize2 = Layouts.row();
        Label utilizeLabel2a = new Label(getTranslation("DC") + ": ");
        TextField utilizeField2a = new TextField();
        utilizeField2a.setTextFormatter(NumericFields.digits());
        Label utilizeLabel2b = new Label(getTranslation("UTILIZE") + ": ");
        TextField utilizeField2b = new TextField();
        utilize2.getChildren().addAll(utilizeLabel2a, utilizeField2a, utilizeLabel2b, utilizeField2b);

        CustomObservableList<String> craftItems = new CustomObservableList<>();
        VBox craftItemsBox = new VBox(5);
        Runnable updateCraftItemsList = () -> {
            craftItemsBox.getChildren().clear();
            for (String item : craftItems.getList()) {
                HBox newItemBox = Layouts.row();
                ItemEntry entry = ItemEntry.parse(item);
                String itemText = entry.withName(getTranslation(entry.name())).toString();
                Label itemLabel = new Label("    " + itemText);
                Button removeButton = new Button(getTranslation("-"));
                removeButton.setOnAction(_ -> {
                    craftItems.remove(item);
                });
                newItemBox.getChildren().addAll(removeButton, itemLabel);
                craftItemsBox.getChildren().add(newItemBox);
            }
        };
        updateCraftItemsList.run();
        craftItems.addListener(_ -> updateCraftItemsList.run());
        
        ObservableList<String> allItemsList = FXCollections.observableArrayList(getTranslations(getAllItems()));
        SuggestionTextField craftItemsField = new SuggestionTextField(getTranslation("ADD_ITEM"), allItemsList);
        
        craftItemsField.setOnSubmit(craftItems::add);

        toolBox.getChildren().addAll(ability, utilize1, utilize2);
        toolBox.setVisible(false);
        toolBox.setManaged(false);

        itemBox.getChildren().addAll(weaponBox, armorBox, shieldBox, toolBox);

        weaponBox.setVisible(false);
        weaponBox.setManaged(false);
        armorBox.setVisible(false);
        armorBox.setManaged(false);
        shieldBox.setVisible(false);
        shieldBox.setManaged(false);
        toolBox.setVisible(false);
        toolBox.setManaged(false);

        itemType.valueProperty().addListener((_, _, selected) -> {
            weaponBox.setVisible(selected.equals("WEAPON"));
            weaponBox.setManaged(selected.equals("WEAPON"));
            armorBox.setVisible(selected.equals("ARMOR"));
            armorBox.setManaged(selected.equals("ARMOR"));
            shieldBox.setVisible(selected.equals("SHIELD"));
            shieldBox.setManaged(selected.equals("SHIELD"));
            toolBox.setVisible(selected.equals("TOOL"));
            toolBox.setManaged(selected.equals("TOOL"));
        });

        Button saveItem = new Button(getTranslation("ADD_UPDATE_ITEM"));
        Button loadItem = new Button(getTranslation("LOAD_SELECTED"));
        Button deleteItem = new Button(getTranslation("DELETE_SELECTED"));
        Button clearSelection = new Button(getTranslation("CLEAR_SELECTION"));
        ObservableList<String> customItems = FXCollections.observableArrayList();
        TooltipComboBox existingItems = new TooltipComboBox(customItems, mainTabPane);    
        existingItems.setPromptText(getTranslation("SELECT_ITEM_TO_LOAD"));    

        Label itemSaveResultLabel = new Label();
        final String[] loadedItemKey = new String[] {null};

        Runnable refreshItems = () -> {
            try {
                List<String> keys = CustomItemWriter.getCustomItemKeys();
                customItems.setAll(keys);
            } catch (IOException ex) {
                System.err.println("Failed to load custom items: " + ex.getMessage());
            }

            existingItems.getSelectionModel().clearSelection();
            existingItems.updateCombinedItems();
            TranslationManager.refresh();
        };
        refreshItems.run();

        loadItem.setOnAction((ActionEvent event) -> {
            String selectedKey = existingItems.getValue();
            if (selectedKey == null || selectedKey.isBlank()) {
                itemSaveResultLabel.setText(getTranslation("SELECT_ITEM_TO_LOAD"));
                return;
            }
            
            try {
                CustomItemWriter.CustomItemData data = CustomItemWriter.getCustomItem(selectedKey);
                if (data == null) {
                    itemSaveResultLabel.setText(getTranslation("ITEM_NOT_FOUND") + selectedKey);
                    refreshItems.run();
                    return;
                }

                itemName.setText(data.getName());
                itemWeight.setText(String.valueOf(data.getWeight()));
                itemCost.setText(String.valueOf(data.getCost()));
                itemDescription.setText(data.getDescription());
                String translatedCostUnit = data.getCostUnit();
                if (translatedCostUnit != null && !translatedCostUnit.isBlank()
                        && itemCostUnit.getItems().contains(translatedCostUnit)) {
                    itemCostUnit.setValue(translatedCostUnit);
                }
                
                String loadedType = data.getType() != null ? data.getType() : "ITEM";
                if (loadedType.equals("ARMOR")
                    && List.of(data.getTags()).contains("SHIELDS")
                        && data.getDexterity() == 0
                        && data.getStrength() == 0
                        && !data.isStealth()) {
                    itemType.setValue("SHIELD");
                    shieldArmorClass.setText(String.valueOf(data.getArmorClass()));
                } else {
                    itemType.setValue(loadedType);
                }
                
                if (loadedType.equals("WEAPON")) {
                    hits.setText(String.valueOf(data.getHits()));
                    damage.setText(String.valueOf(data.getDamage()));
                    versatileHits.setText(data.getVersatileHits() > 0 ? String.valueOf(data.getVersatileHits()) : "");
                    versatileDamage.setText(data.getVersatileDamage() > 0 ? String.valueOf(data.getVersatileDamage()) : "");
                    masteryComboBox.setValue(data.getMastery() == null || data.getMastery().isBlank()
                        ? null
                        : data.getMastery());
                    shortRange.setText(data.getShortRange() > 0 ? String.valueOf(data.getShortRange()) : "");
                    longRange.setText(data.getLongRange() > 0 ? String.valueOf(data.getLongRange()) : "");
                    ammoComboBox.setValue(data.getAmmo() == null || data.getAmmo().isBlank()
                        ? null
                        : data.getAmmo());
                    selectListValues(attributesList, data.getAttributes());
                    selectListValues(propertiesList, data.getProperties());
                    selectListValues(weaponTagsList, data.getTags());
                    updateWeaponConditionalFields.run();
                } else if (loadedType.equals("ARMOR")) {
                    armorClass.setText(String.valueOf(data.getArmorClass()));
                    switch (data.getDexterity()) {
                        case 0 -> {
                            dexterityMode.setValue("NO_BONUS");
                            dexterityLimit.clear();
                        }
                        case -1 -> {
                            dexterityMode.setValue("FULL_BONUS");
                            dexterityLimit.clear();
                        }
                        default -> {
                            dexterityMode.setValue("LIMITED_BONUS");
                            dexterityLimit.setText(String.valueOf(data.getDexterity()));
                        }
                    }
                    
                    if (data.getStrength() > 0) {
                        strengthRequirement.setSelected(true);
                        requiredStrength.setText(String.valueOf(data.getStrength()));
                    } else {
                        strengthRequirement.setSelected(false);
                        requiredStrength.clear();
                    }
                    stealthDisadvantage.setSelected(data.isStealth());
                    armorTagsComboBox.setValue(data.getTags() == null || data.getTags().length == 0
                        ? null
                        : data.getTags()[0]);
                }
                
                loadedItemKey[0] = data.getKey();
                itemSaveResultLabel.setText(getTranslation("LOADED") + " " + data.getKey());
            } catch (IOException ex) {
                itemSaveResultLabel.setText(getTranslation("FAILED_TO_LOAD_ITEM") + ": " + ex.getMessage());
            }
        });

        clearSelection.setOnAction(_ -> {
            refreshItems.run();
        });

        deleteItem.setOnAction(_ -> {
            String selectedKey = existingItems.getValue();
            if (selectedKey == null || selectedKey.isBlank()) {
                itemSaveResultLabel.setText(getTranslation("SELECT_ITEM_TO_DELETE"));
                return;
            }

            try {
                CustomItemWriter.deleteItem(selectedKey);
                if (selectedKey.equals(loadedItemKey[0])) {
                    loadedItemKey[0] = null;
                    itemName.clear();
                    itemWeight.clear();
                    itemCost.clear();
                    itemDescription.clear();
                    hits.clear();
                    damage.clear();
                    versatileHits.clear();
                    versatileDamage.clear();
                    shortRange.clear();
                    longRange.clear();
                    ammoComboBox.setValue(null);
                    masteryComboBox.setValue(null);
                    attributesList.getSelectionModel().clearSelection();
                    propertiesList.getSelectionModel().clearSelection();
                    weaponTagsList.getSelectionModel().clearSelection();
                    armorClass.clear();
                    dexterityMode.setValue("NO_BONUS");
                    dexterityLimit.clear();
                    strengthRequirement.setSelected(false);
                    requiredStrength.clear();
                    stealthDisadvantage.setSelected(false);
                    armorTagsComboBox.setValue(null);
                    shieldArmorClass.clear();
                }
                refreshItems.run();
                itemSaveResultLabel.setText(getTranslation("DELETED") + ": " + selectedKey);
            } catch (java.io.IOException ex) {
                itemSaveResultLabel.setText(getTranslation("FAILED_TO_DELETE") + ": " + ex.getMessage());
            }
        });

        saveItem.setOnAction(_ -> {
            String name = itemName.getText();
            String weightText = itemWeight.getText();
            String costText = itemCost.getText();
            String costUnit = itemCostUnit.getValue();
            String description = itemDescription.getText();
            String itemTypeValue = itemType.getValue();

            if (name == null || name.trim().isEmpty()) {
                itemSaveResultLabel.setText(getTranslation("ITEM_NAME_REQUIRED"));
                return;
            }

            if (weightText == null || weightText.isBlank() || costText == null || costText.isBlank()) {
                itemSaveResultLabel.setText(getTranslation("WEIGHT_AND_COST_REQUIRED"));
                return;
            }

            try {
                int weightValue = Integer.parseInt(weightText);
                int costValue = Integer.parseInt(costText);
                String key;

                switch (itemTypeValue) {
                    case "WEAPON" -> {
                        String hitsText = hits.getText();
                        String damageText = damage.getText();
                        if (hitsText == null || hitsText.isBlank() || damageText == null || damageText.isBlank()) {
                            itemSaveResultLabel.setText(getTranslation("WEAPON_REQUIRES_HITS_AND_DAMAGE"));
                            return;
                        }
                        int hitsValue = Integer.parseInt(hitsText);
                        int damageValue = Integer.parseInt(damageText);

                        Integer versatileHitsValue = null;
                        Integer versatileDamageValue = null;
                        if (propertiesList.getSelectionModel().getSelectedItems().contains("VERSATILE")) {
                            String versatileHitsText = versatileHits.getText();
                            String versatileText = versatileDamage.getText();
                            if (versatileText == null || versatileText.isBlank() || versatileHitsText == null || versatileHitsText.isBlank()) {
                                itemSaveResultLabel.setText(getTranslation("VERSATILE_REQUIRES_2HAND_DAMAGE"));
                                return;
                            }
                            versatileDamageValue = Integer.valueOf(versatileText);
                            versatileHitsValue = Integer.valueOf(versatileHitsText);
                        }

                        Integer shortRangeValue = null;
                        Integer longRangeValue = null;
                        List<String> selectedTags = List.copyOf(weaponTagsList.getSelectionModel().getSelectedItems());
                        if (selectedTags.contains("RANGED") || selectedTags.contains("THROWN")) {
                            String shortRangeText = shortRange.getText();
                            String longRangeText = longRange.getText();
                            if (shortRangeText == null || shortRangeText.isBlank() || longRangeText == null || longRangeText.isBlank()) {
                                itemSaveResultLabel.setText(getTranslation("RANGED_WEAPONS_REQUIRE_RANGE"));
                                return;
                            }
                            shortRangeValue = Integer.valueOf(shortRangeText);
                            longRangeValue = Integer.valueOf(longRangeText);
                        }

                        String ammo = null;
                        List<String> selectedProperties = List.copyOf(propertiesList.getSelectionModel().getSelectedItems());
                        if (selectedProperties.contains("AMMUNITION")) {
                            ammo = ammoComboBox.getValue();
                            if (ammo == null || ammo.isBlank()) {
                                itemSaveResultLabel.setText(getTranslation("AMMUNITION_REQUIRED"));
                                return;
                            }
                        }

                        key = CustomItemWriter.upsertWeapon(
                            name, weightValue, costValue, costUnit, description,
                            hitsValue,
                            damageValue,
                            versatileHitsValue,
                            versatileDamageValue,
                            List.copyOf(attributesList.getSelectionModel().getSelectedItems()).toArray(String[]::new),
                            selectedProperties.toArray(String[]::new),
                            selectedTags.toArray(String[]::new),
                            masteryComboBox.getValue(),
                            shortRangeValue,
                            longRangeValue,
                            ammo
                        );
                    }
                    case "ARMOR" -> {
                        String acText = armorClass.getText();
                        if (acText == null || acText.isBlank()) {
                            itemSaveResultLabel.setText(getTranslation("ARMOR_REQUIRES_ARMOR_CLASS"));
                            return;
                        }
                        int ac = Integer.parseInt(acText);

                        int dex = switch (dexterityMode.getValue()) {
                            case "FULL_BONUS" -> -1;
                            case "LIMITED_BONUS" -> {
                                String limit = dexterityLimit.getText();
                                if (limit == null || limit.isBlank()) {
                                    itemSaveResultLabel.setText(getTranslation("DEXTERITY_BONUS_LIMIT_REQUIRED"));
                                    yield 0;
                                }
                                yield Integer.parseInt(limit);
                            }
                            default -> 0;
                        };

                        int str = 0;
                        if (strengthRequirement.isSelected()) {
                            String strText = requiredStrength.getText();
                            if (strText == null || strText.isBlank()) {
                                itemSaveResultLabel.setText(getTranslation("STRENGTH_REQUIREMENT_REQUIRED"));
                                return;
                            }
                            str = Integer.parseInt(strText);
                        }

                        key = CustomItemWriter.upsertArmor(
                            name, weightValue, costValue, costUnit, description,
                            ac,
                            dex,
                            str,
                            stealthDisadvantage.isSelected(),
                            new String[] {armorTagsComboBox.getValue()}
                        );
                    }
                    case "SHIELD" -> {
                        String acText = shieldArmorClass.getText();
                        if (acText == null || acText.isBlank()) {
                            itemSaveResultLabel.setText(getTranslation("SHIELD_REQUIRES_ARMOR_CLASS"));
                            return;
                        }
                        int ac = Integer.parseInt(acText);
                        key = CustomItemWriter.upsertArmor(
                            name,
                            weightValue,
                            costValue,
                            costUnit,
                            description,
                            ac,
                            0,
                            0,
                            false,
                            new String[] {"SHIELDS"}
                        );
                    }
                    default -> key = CustomItemWriter.upsertItem(name, weightValue, costValue, costUnit, description);
                }

                if (loadedItemKey[0] != null && !loadedItemKey[0].equals(key)) {
                    CustomItemWriter.deleteItem(loadedItemKey[0]);
                }

                itemSaveResultLabel.setText(getTranslation("SAVED_AS") + ": " + key);
                loadedItemKey[0] = null;
                itemName.clear();
                itemWeight.clear();
                itemCost.clear();
                itemDescription.clear();
                hits.clear();
                damage.clear();
                versatileDamage.clear();
                shortRange.clear();
                longRange.clear();
                ammoComboBox.setValue(null);
                masteryComboBox.setValue(null);
                attributesList.getSelectionModel().clearSelection();
                propertiesList.getSelectionModel().clearSelection();
                weaponTagsList.getSelectionModel().clearSelection();
                updateWeaponConditionalFields.run();
                armorClass.clear();
                dexterityMode.setValue("NO_BONUS");
                dexterityLimit.clear();
                strengthRequirement.setSelected(false);
                requiredStrength.clear();
                stealthDisadvantage.setSelected(false);
                armorTagsComboBox.setValue(null);
                shieldArmorClass.clear();
                itemType.setValue("ITEM");
                itemCostUnit.getSelectionModel().select(2);
                refreshItems.run();
            } catch (IllegalArgumentException | java.io.IOException ex) {
                itemSaveResultLabel.setText(getTranslation("FAILED_TO_SAVE") + ": " + ex.getMessage());
            }
        });

        itemBox.getChildren().addAll(
            saveItem,
            existingItems,
            loadItem,
            deleteItem,
            clearSelection,
            itemSaveResultLabel
        );
        refreshItems.run();

        TitledPane customBackgroundsPane = new TitledPane();
        customBackgroundsPane.setText(getTranslation("CUSTOM_BACKGROUNDS"));
        gridPane.add(customBackgroundsPane, 2, 0, 1, 2);
        VBox backgroundBox = new VBox(5);
        customBackgroundsPane.setContent(backgroundBox);

        TextField backgroundName = new TextField();
        backgroundName.setPromptText(getTranslation("BACKGROUND_NAME"));
        backgroundBox.getChildren().add(backgroundName);

        Label abilitiesLabel = new Label(getTranslation("ABILITIES") + " (" + getTranslation("HOLD_MESSAGE") + ")");
        TooltipListView abilitiesList = new TooltipListView(FXCollections.observableArrayList(getStrings("abilities")), mainTabPane);
        configListView(abilitiesList);
        backgroundBox.getChildren().addAll(abilitiesLabel, abilitiesList);

        Label skillsLabel = new Label(getTranslation("SKILLS") + " (" + getTranslation("HOLD_MESSAGE") + ")");
        TooltipListView skillsList = new TooltipListView(FXCollections.observableArrayList(getStrings("skills")), mainTabPane);
        configListView(skillsList);
        backgroundBox.getChildren().addAll(skillsLabel, skillsList);

        HBox featsBox = Layouts.row();
        Label featLabel = new Label(getTranslation("FEAT") + ": ");
        TooltipComboBox featComboBox = new TooltipComboBox(FXCollections.observableArrayList(getOriginFeats()), mainTabPane);
        featComboBox.getSelectionModel().selectFirst();
        featsBox.getChildren().addAll(featLabel, featComboBox);
        backgroundBox.getChildren().add(featsBox);

        HBox toolsBox = Layouts.row();
        Label toolLabel = new Label(getTranslation("TOOL") + ": ");
        TooltipComboBox toolComboBox = new TooltipComboBox(FXCollections.observableArrayList(getTools()), mainTabPane);
        toolComboBox.getSelectionModel().selectFirst();
        toolsBox.getChildren().addAll(toolLabel, toolComboBox);
        backgroundBox.getChildren().add(toolsBox);

        Label equipmentLabel = new Label(getTranslation("EQUIPMENT_A") + ":");

        CustomObservableList<String> equipmentItems = new CustomObservableList<>();
        VBox itemsBox = new VBox(5);
        Runnable updateEquipmentList = () -> {
            itemsBox.getChildren().clear();
            for (String item : equipmentItems.getList()) {
                HBox newItemBox = Layouts.row();
                ItemEntry entry = ItemEntry.parse(item);
                String itemText = entry.withName(getTranslation(entry.name())).toString();
                Label itemLabel = new Label("    " + itemText);
                Button removeButton = new Button(getTranslation("-"));
                removeButton.setOnAction(_ -> {
                    equipmentItems.remove(item);
                });
                newItemBox.getChildren().addAll(removeButton, itemLabel);
                itemsBox.getChildren().add(newItemBox);
            }
        };
        updateEquipmentList.run();
        equipmentItems.addListener(_ -> updateEquipmentList.run());
        
        SuggestionTextField equipmentsA = new SuggestionTextField(getTranslation("ADD_ITEM"), allItemsList);
        
        equipmentsA.setOnSubmit(equipmentItems::add);

        HBox equipmentsBox = Layouts.row();
        TextField equipmentsB = new TextField();
        equipmentsB.setPromptText(getTranslation("EQUIPMENT_B"));
        equipmentsB.setTextFormatter(NumericFields.digits());
        Label labelB = new Label(getTranslation("GOLD"));
        equipmentsBox.getChildren().addAll(equipmentsB, labelB);

        backgroundBox.getChildren().addAll(equipmentLabel, itemsBox, equipmentsA, equipmentsBox);

        TextArea backgroundDescription = new TextArea();
        backgroundDescription.setPromptText(getTranslation("BACKGROUND_DESCRIPTION"));
        backgroundBox.getChildren().add(backgroundDescription);

        Button saveBackground = new Button(getTranslation("ADD_UPDATE_BACKGROUND"));
        Button loadBackground = new Button(getTranslation("LOAD_SELECTED"));
        Button deleteBackground = new Button(getTranslation("DELETE_SELECTED"));
        Button clearBackground = new Button(getTranslation("CLEAR_SELECTION"));
        ObservableList<String> customBackgrounds = FXCollections.observableArrayList();
        TooltipComboBox existingBackgrounds = new TooltipComboBox(customBackgrounds, mainTabPane);
        existingBackgrounds.setPromptText(getTranslation("SELECT_BACKGROUND_TO_LOAD"));

        Label backgroundSaveResultLabel = new Label();
        final String[] loadedBackgroundKey = new String[] {null};

        Runnable refreshBackgrounds = () -> {
            try {
                List<String> keys = CustomBackgroundWriter.getCustomBackgroundKeys();
                customBackgrounds.setAll(keys);
            } catch (IOException ex) {
                System.err.println("Failed to load custom backgrounds: " + ex.getMessage());
            }

            existingBackgrounds.getSelectionModel().clearSelection();
            existingBackgrounds.updateCombinedItems();
            TranslationManager.refresh();
        };
        refreshBackgrounds.run();

        loadBackground.setOnAction((ActionEvent event) -> {
            String selectedKey = existingBackgrounds.getValue();
            if (selectedKey == null || selectedKey.isBlank()) {
                backgroundSaveResultLabel.setText(getTranslation("SELECT_BACKGROUND_TO_LOAD"));
                return;
            }
            
            try {
                CustomBackgroundWriter.CustomBackgroundData data = CustomBackgroundWriter.getCustomBackground(selectedKey);
                if (data == null) {
                    backgroundSaveResultLabel.setText(getTranslation("BACKGROUND_NOT_FOUND") + selectedKey);
                    refreshBackgrounds.run();
                    return;
                }

                backgroundName.setText(data.getName());
                selectListValues(abilitiesList, data.getAbilities());
                selectListValues(skillsList, data.getSkills());
                featComboBox.setValue(data.getFeat() != null && !data.getFeat().isBlank()
                    ? data.getFeat()
                    : null);
                toolComboBox.setValue(data.getTool() != null && !data.getTool().isBlank()
                    ? data.getTool()
                    : null);
                equipmentItems.setAll(List.of(data.getEquipmentA()));
                equipmentsA.clear();
                equipmentsB.setText(data.getEquipmentB() > 0 ? String.valueOf(data.getEquipmentB()) : "");
                backgroundDescription.setText(data.getDescription());

                loadedBackgroundKey[0] = data.getKey();
                backgroundSaveResultLabel.setText(getTranslation("LOADED") + " " + data.getKey());
            } catch (IOException ex) {
                backgroundSaveResultLabel.setText(getTranslation("FAILED_TO_LOAD_BACKGROUND") + ": " + ex.getMessage());
            }
        });

        clearBackground.setOnAction(_ -> {
            refreshBackgrounds.run();
        });

        deleteBackground.setOnAction(_ -> {
            String selectedKey = existingBackgrounds.getValue();
            if (selectedKey == null || selectedKey.isBlank()) {
                backgroundSaveResultLabel.setText(getTranslation("SELECT_BACKGROUND_TO_DELETE"));
                return;
            }

            try {
                CustomBackgroundWriter.deleteBackground(selectedKey);
                if (selectedKey.equals(loadedBackgroundKey[0])) {
                    loadedBackgroundKey[0] = null;
                    backgroundName.clear();
                    abilitiesList.getSelectionModel().clearSelection();
                    skillsList.getSelectionModel().clearSelection();
                    featComboBox.setValue(null);
                    toolComboBox.setValue(null);
                    equipmentItems.clear();
                    equipmentsA.clear();
                    equipmentsB.clear();
                    backgroundDescription.clear();
                }
                refreshBackgrounds.run();
                backgroundSaveResultLabel.setText(getTranslation("DELETED") + ": " + selectedKey);
            } catch (java.io.IOException ex) {
                backgroundSaveResultLabel.setText(getTranslation("FAILED_TO_DELETE") + ": " + ex.getMessage());
            }
        });

        saveBackground.setOnAction(_ -> {
            String name = backgroundName.getText();
            String description = backgroundDescription.getText();
            List<String> abilities = List.copyOf(abilitiesList.getSelectionModel().getSelectedItems());
            List<String> skills = List.copyOf(skillsList.getSelectionModel().getSelectedItems());
            String tool = toolComboBox.getValue();
            String feat = featComboBox.getValue();
            List<String> equipmentA = List.copyOf(equipmentItems.getList());
            String equipmentBValue = equipmentsB.getText();

            if (name == null || name.trim().isEmpty()) {
                backgroundSaveResultLabel.setText(getTranslation("BACKGROUND_NAME_REQUIRED"));
                return;
            }

            if (equipmentBValue == null || equipmentBValue.isBlank()) {
                backgroundSaveResultLabel.setText(getTranslation("EQUIPMENT_B_REQUIRED"));
            }

            try {
                int equipmentB = Integer.parseInt(equipmentBValue);
                String key = CustomBackgroundWriter.upsertBackground(
                    name, description, tool, feat, abilities.toArray(String[]::new), skills.toArray(String[]::new), equipmentA.toArray(String[]::new), equipmentB
                );

                if (loadedBackgroundKey[0] != null && !loadedBackgroundKey[0].equals(key)) {
                    CustomBackgroundWriter.deleteBackground(loadedBackgroundKey[0]);
                }

                backgroundSaveResultLabel.setText(getTranslation("SAVED_AS") + ": " + key);
                loadedBackgroundKey[0] = null;
                backgroundName.clear();
                abilitiesList.getSelectionModel().clearSelection();
                skillsList.getSelectionModel().clearSelection();
                featComboBox.setValue(null);
                toolComboBox.setValue(null);
                equipmentItems.clear();
                equipmentsA.clear();
                equipmentsB.clear();
                backgroundDescription.clear();
                refreshBackgrounds.run();
            } catch (IllegalArgumentException | java.io.IOException ex) {
                backgroundSaveResultLabel.setText(getTranslation("FAILED_TO_SAVE") + ": " + ex.getMessage());
            }
        });

        backgroundBox.getChildren().addAll(
            saveBackground,
            existingBackgrounds,
            loadBackground,
            deleteBackground,
            clearBackground,
            backgroundSaveResultLabel
        );
        refreshBackgrounds.run();

        // Set the GridPane inside a ScrollPane so long forms remain usable.
        Layouts.percentColumns(gridPane, 24, 34, 42);
        Layouts.alignTop(gridPane);
        for (TitledPane pane : new TitledPane[] {customValues, customItemsPane, customBackgroundsPane}) {
            pane.setMaxWidth(Double.MAX_VALUE);
        }
        ScrollPane scrollPane = new ScrollPane(gridPane);
        scrollPane.setFitToWidth(true);
        scrollPane.setPannable(true);
        setContent(scrollPane);
    }

    // Helper method to get translations
    private String getTranslation(String key) {
        return TranslationManager.getTranslation(key);
    }

    private static void configListView(TooltipListView listView) {
        listView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        listView.getStyleClass().add("auto-fit-list-view");
        listView.setMinHeight(Region.USE_PREF_SIZE);
        listView.setMaxHeight(Region.USE_PREF_SIZE);
        listView.setFixedCellSize(24);
        listView.prefHeightProperty().bind(
            Bindings.size(listView.getItems())
                .multiply(listView.getFixedCellSize())
                .add(2)
        );
    }

    private static void selectListValues(TooltipListView listView, String[] values) {
        listView.getSelectionModel().clearSelection();
        if (values == null) {
            return;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                listView.getSelectionModel().select(value);
            }
        }
    }

    private String[] getStrings(String... key) {
        return GroupManager.getInstance().getStrings(key);
    }

    private String[] getAmmos() {
        return ItemManager.getInstance().getAmmos();
    }

    private String[] getOriginFeats() {
        return GroupManager.getInstance().getOriginFeats();
    }

    private String[] getAllItems() {
        return ItemManager.getInstance().getAllItems();
    }

    private String[] getTranslations(String[] originals) {
        return TranslationManager.getTranslations(originals);
    }

    private String[] getTools() {
        return ItemManager.getInstance().getTools();
    }
}