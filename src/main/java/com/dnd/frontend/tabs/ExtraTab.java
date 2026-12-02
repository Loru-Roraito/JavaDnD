package com.dnd.frontend.tabs;

import java.util.function.UnaryOperator;

import com.dnd.frontend.Layouts;
import com.dnd.frontend.NumericFields;
import com.dnd.frontend.ViewModel;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.portrait.PortraitPane;
import com.dnd.frontend.tooltip.TooltipLabel;

import javafx.beans.binding.Bindings;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ExtraTab extends Tab{
    public ExtraTab(ViewModel character){
        setText(getTranslation("EXTRA"));
        GridPane gridPane = new GridPane();
        gridPane.getStyleClass().add("grid-pane");
        
        VBox parametersBox = new VBox(5);
        TooltipLabel heightLabel = new TooltipLabel("HEIGHT");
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
        
        TooltipLabel weightLabel = new TooltipLabel("WEIGHT");
        parametersBox.getChildren().add(weightLabel);

        TextField weight = new TextField();
        weight.setTextFormatter(new TextFormatter<>(filter));

        parametersBox.getChildren().add(weight);
        weight.textProperty().bindBidirectional(character.getWeight());

        TooltipLabel type = new TooltipLabel("", "");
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
            type.setTooltipId(value);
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

        TitledPane portrait = new TitledPane(getTranslation("PORTRAIT"), new PortraitPane(character));
        portrait.setCollapsible(false);
        gridPane.add(portrait, 1, 0, 1, 2);
        GridPane customGrid = new GridPane();
        customGrid.getStyleClass().add("grid-pane");
        customValues.setContent(customGrid);

        TooltipLabel hpLabel = new TooltipLabel(getTranslation("HIT_POINTS_BONUS") + ": ", "HIT_POINTS_BONUS");
        TextField hpField = new TextField();
        NumericFields.bind(hpField, character.getCustomHealth(), 4);

        HBox hpBox = Layouts.row();
        hpBox.getChildren().add(hpLabel);
        hpBox.getChildren().add(hpField);
        customGrid.add(hpBox, 0, 0, 3 ,1);

        TooltipLabel customArmorClassLabel = new TooltipLabel(getTranslation("ARMOR_CLASS") + ": ", "ARMOR_CLASS");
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

        // Set the GridPane inside a ScrollPane so long forms remain usable.
        Layouts.percentColumns(gridPane, 40);
        Layouts.alignTop(gridPane);
        customValues.setMaxWidth(Double.MAX_VALUE);
        ScrollPane scrollPane = new ScrollPane(gridPane);
        scrollPane.setFitToWidth(true);
        scrollPane.setPannable(true);
        setContent(scrollPane);
    }

    // Helper method to get translations
    private String getTranslation(String key) {
        return TranslationManager.getTranslation(key);
    }
}