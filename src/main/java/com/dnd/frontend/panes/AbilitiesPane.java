package com.dnd.frontend.panes;

import java.util.ArrayList;
import java.util.List;

import com.dnd.backend.GroupManager;
import com.dnd.frontend.ViewModel;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tabs.InfoTab;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.dnd.frontend.tooltip.TooltipLabel;
import com.dnd.frontend.tooltip.TooltipTitledPane;
import com.dnd.utils.ThrowManager;

import javafx.beans.binding.Bindings;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

public class AbilitiesPane extends GridPane {
    private final ViewModel character;
    private final TabPane mainTabPane;
    private final InfoTab infoTab;
    private final GridPane abilitiesSection = new GridPane();
    private final String[] abilityNames = getStrings("abilities");
    private final List<TooltipComboBox> comboBoxes = new ArrayList<>();
    private final List<Button> minuses = new ArrayList<>();
    private final List<Label> labels = new ArrayList<>();
    private final List<Button> pluses = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();
    private final List<TextField> customs= new ArrayList<>();

    private final Label points = new Label();

    public AbilitiesPane(ViewModel character, TabPane mainTabPane, InfoTab infoTab) {
        getStyleClass().add("grid-pane");
        this.character = character;
        this.mainTabPane = mainTabPane;
        this.infoTab = infoTab;
        // Create sections for abilities, skills, and saving throws
        abilitiesSection.getStyleClass().add("grid-pane");
        GridPane skillsSection = new GridPane();
        skillsSection.getStyleClass().add("grid-pane");
        GridPane saveThrowsSection = new GridPane();
        saveThrowsSection.getStyleClass().add("grid-pane");

        TooltipTitledPane abilitiesPane = new TooltipTitledPane(getTranslation("ABILITIES"), abilitiesSection);
        TooltipTitledPane skillsPane = new TooltipTitledPane(getTranslation("SKILLS"), skillsSection);
        TooltipTitledPane saveThrowsPane = new TooltipTitledPane(getTranslation("SAVE_THROWS"), saveThrowsSection);
        abilitiesPane.setCollapsible(false);
        skillsPane.setCollapsible(false);
        saveThrowsPane.setCollapsible(false);

        // Set up each section
        setupAbilitiesGeneration();
        setupSkills(skillsSection);
        setupSavingThrows(saveThrowsSection);
    
        // Add sections to the main VBox
        add(abilitiesPane, 0, 0);
        add(skillsPane, 1, 0);
        add(saveThrowsPane, 0, 1);

        GridPane.setRowSpan(skillsPane, 2);

        // Both columns share the panel's width, instead of leaving an empty strip on the right
        for (int i = 0; i < 2; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setHgrow(Priority.ALWAYS);
            column.setFillWidth(true);
            getColumnConstraints().add(column);
        }
    }

    private void setupAbilitiesGeneration() {
        for (int i = 0; i < abilityNames.length; i++) {
            int index = i; // Capture the index for use in the lambda
            
            String ability = abilityNames[i];

            // Ability name
            abilitiesSection.add(new TooltipLabel(getTranslation(ability), mainTabPane), 0, i); // Column 0, Row i

            // Checkboxes for +1 and +2 bonuses
            CheckBox bonusOne = new CheckBox();
            CheckBox bonusTwo = new CheckBox();
            abilitiesSection.add(bonusOne, 1, i); // Column 1, Row i
            abilitiesSection.add(bonusTwo, 2, i); // Column 2, Row i

            // This needs to be before the bidirectional binding, otherwise the value will be changed before the checkbox realizes it's selecated
            bonusOne.disableProperty().bind(character.getAvailablePlusOne(index).not());
            bonusTwo.disableProperty().bind(character.getAvailablePlusTwo(index).not());

            bonusOne.visibleProperty().bind(character.isEditing());
            bonusTwo.visibleProperty().bind(character.isEditing());
            bonusOne.managedProperty().bind(character.isEditing());
            bonusTwo.managedProperty().bind(character.isEditing());

            // Bind the CheckBox states to the Character's Boolean properties
            bonusOne.selectedProperty().bindBidirectional(character.getAbilityPlusOne(index));
            bonusTwo.selectedProperty().bindBidirectional(character.getAbilityPlusTwo(index));

            bonusOne.disabledProperty().addListener((_, _, newValue) -> {
                if (newValue) {
                    bonusOne.setSelected(false); // Uncheck the box if disabled
                }
            });
            
            bonusTwo.disabledProperty().addListener((_, _, newValue) -> {
                if (newValue) {
                    bonusTwo.setSelected(false); // Uncheck the box if disabled
                }
            });

            // Final value display
            Label finalValue = new Label();
            // Bind the text of the label to the ability value and modifier
            Runnable updateFinalValue = () -> {
                finalValue.textProperty().set(
                    character.getAbility(index).get() + " (" + character.getAbilityModifier(index).get() + ")"
                );
            };
            updateFinalValue.run();
            character.getAbility(index).addListener(_ -> updateFinalValue.run());
            character.getAbilityModifier(index).addListener(_ -> updateFinalValue.run());
            abilitiesSection.add(finalValue, 6, i);
        }

        // Generate abilities UI based on the generation type
        generateAbilitiesUI();
    }

    private void generateAbilitiesUI() {
        // Loop through abilities and add them to the GridPane
        for (int i = 0; i < abilityNames.length; i++) {
            int index = i; // Capture the index for use in the lambda

            // ComboBox for selecting the starting value
            TooltipComboBox comboBox = new TooltipComboBox(character.getSelectableAbilities(), mainTabPane);

            // Add the ComboBox to the list
            comboBoxes.add(comboBox);

            Button minus = new Button("-");
            minuses.add(minus);
            Label label = new Label();
            labels.add(label);
            Button plus = new Button("+");
            pluses.add(plus);

            label.textProperty().bind(character.getAbilityBaseShown(i));

            // Add event handlers for the buttons
            minus.setOnAction(_ -> {
                character.abilityBaseMinus(index);
            });

            plus.setOnAction(_ -> {
                character.abilityBasePlus(index);
            });

            // Bind the disable property of the minus button
            minus.disableProperty().bind(character.getAvailableMinus(index).not());
            plus.disableProperty().bind(character.getAvailablePlus(index).not());

            Button button = new Button();
            buttons.add(button);

            button.setText(getTranslation("RANDOM"));
            button.textProperty().bindBidirectional(character.getAbilityBaseShown(i));

            button.setOnAction(_ -> {
                String currentValue = button.getText();
                if (currentValue.equals("RANDOM")) {
                    int result = rollFourDropLowest();
                    button.setText(String.valueOf(result));
                } else {
                    button.setText(getTranslation("RANDOM"));
                }
            });

            TextField custom = new TextField();
            customs.add(custom);

            // Not a TextFormatter: this field is bound to a value that can also be RANDOM
            custom.textProperty().addListener((_, oldValue, newValue) -> {
                if (!newValue.matches("\\d*")) { // Allow only digits
                    custom.setText(oldValue); // Revert to the old value if invalid input is detected
                }
            });

            custom.visibleProperty().bind(character.isEditing());
            custom.managedProperty().bind(character.isEditing());
        }

        chooseAbilitiesUI();
    }
        
    public void chooseAbilitiesUI() {
        String generationType = character.getGenerationMethod().get();

        for (int i = 0; i < abilityNames.length; i++) {
            ComboBox<String> comboBox = comboBoxes.get(i);
            Button minus = minuses.get(i);
            Label label = labels.get(i);
            Button plus = pluses.get(i);
            Button button = buttons.get(i);
            TextField custom = customs.get(i);

            if (generationType.equals("STANDARD_ARRAY")) {
                comboBox.valueProperty().bindBidirectional(character.getAbilityBaseShown(i));

                abilitiesSection.add(comboBox, 3, i); // Column 3, Row i
            } else {
                comboBox.valueProperty().unbindBidirectional(character.getAbilityBaseShown(i));

                abilitiesSection.getChildren().remove(comboBox);
            }

            if (generationType.equals("POINT_BUY")) {
                abilitiesSection.add(minus, 3, i);
                abilitiesSection.add(label, 4, i);
                abilitiesSection.add(plus, 5, i);
            } else {
                abilitiesSection.getChildren().remove(minus);
                abilitiesSection.getChildren().remove(label);
                abilitiesSection.getChildren().remove(plus);
            }

            if (generationType.equals("CUSTOM")) {
                abilitiesSection.add(custom, 3, i);
                custom.textProperty().bindBidirectional(character.getAbilityBaseShown(i));
            } else {
                abilitiesSection.getChildren().remove(custom);
                custom.textProperty().unbindBidirectional(character.getAbilityBaseShown(i));
                custom.textProperty().set("10"); // Clear the text field
            }

            if (generationType.equals("RANDOM")) {
                button.setText(getTranslation("RANDOM"));

                abilitiesSection.add(button, 3, i); // Column 3, Row i
            } else {
                abilitiesSection.getChildren().remove(button);
            }
        }

        if (generationType.equals("POINT_BUY")) {
            abilitiesSection.add(points, 0, 6);
            points.textProperty().bind(
                Bindings.concat(getTranslation("POINTS"), ": ", character.getGenerationPoints().get())
            );
        } else {
            abilitiesSection.getChildren().remove(points);
        }
    }

    private void setupSkills(GridPane skillsArea) {
        // Fetch the skills
        String[] skillNames = getStrings("skills");

        for (int i = 0; i < skillNames.length; i++) {
            int index = i; // Capture the index for use in the lambda

            String skill = skillNames[i];

            // Skill name
            TooltipLabel label = new TooltipLabel(getTranslation(skill), mainTabPane);
            skillsArea.add(label, 3, i);

            // Checkboxes for proficiency and expertise
            CheckBox proficiency = new CheckBox();
            skillsArea.add(proficiency, 1, i);

            CheckBox expertise = new CheckBox();
            skillsArea.add(expertise, 0, i);

            Runnable enableProficiency = () -> {
                boolean proficiencyDisable = !character.getAvailableSkill(index).get() || (!character.isEditing().get() && (!character.isLevelingUp().get() || character.getSkillProficiency(index).get()));
                proficiency.setDisable(proficiencyDisable);
                proficiency.setManaged(!proficiencyDisable || character.getSkillProficiency(index).get());
                proficiency.setVisible(!proficiencyDisable || character.getSkillProficiency(index).get());
                boolean expertiseDisable = !character.getAvailableExpertise(index).get() || (!character.isEditing().get() && (!character.isLevelingUp().get() || character.getSkillExpertise(index).get()));
                expertise.setDisable(expertiseDisable);
                expertise.setManaged(!expertiseDisable || character.getSkillExpertise(index).get());
                expertise.setVisible(!expertiseDisable || character.getSkillExpertise(index).get());
            };
            enableProficiency.run();
            character.getAvailableSkill(index).addListener(_ -> enableProficiency.run());
            character.isEditing().addListener(_ -> enableProficiency.run());
            character.isLevelingUp().addListener(_ -> enableProficiency.run());
            character.getSkillProficiency(index).addListener(_ -> enableProficiency.run());
            character.getSkillExpertise(index).addListener(_ -> enableProficiency.run());

            proficiency.selectedProperty().bindBidirectional(character.getSkillProficiency(index));
            expertise.selectedProperty().bindBidirectional(character.getSkillExpertise(index));
            // Button to roll a D20
            Button rollButton = new Button(String.valueOf(character.getSkillModifier(index).get()));
            character.getSkillModifier(index).addListener(_ -> {
                rollButton.setText(String.valueOf(character.getSkillModifier(index).get()));
            });

            // Add a listener to the button to roll
            boolean isStealth = skill.equals("STEALTH");
            rollButton.setOnAction(_ -> {
                infoTab.throwDie(1, 20, character.getSkillModifier(index).get(), false,
                    character.getPoisoned().get() || (isStealth && character.getArmor().get().getStealth()),
                    character.getSkillAbilities()[index]);
            });
            skillsArea.add(rollButton, 2, i);
        }
    }

    private void setupSavingThrows(GridPane savingThrowsArea) {
        for (int i = 0; i < abilityNames.length; i++) {
            int index = i; // Capture the index for use in the lambda

            String savingThrow = abilityNames[i];
            
            // Saving throw name
            TooltipLabel label = new TooltipLabel(getTranslation(savingThrow), mainTabPane);
            savingThrowsArea.add(label, 0, i); // Column 0, Row i
    
            // Checkboxes for proficiency and specialty
            CheckBox proficiency = new CheckBox();
            savingThrowsArea.add(proficiency, 1, i); // Column 1, Row i

            proficiency.selectedProperty().bind(character.getSavingThrowProficiency(index));
            proficiency.setDisable(true);
    
            // Button to roll a D20
            Button rollButton = new Button(String.valueOf(character.getSavingThrowModifier(index).get()));
            character.getSavingThrowModifier(index).addListener(_ -> {
                rollButton.setText(String.valueOf(character.getSavingThrowModifier(index).get()));
            });

            // Add a listener to the button to roll
            switch (index) {
                case 0 -> // Strength saving throw
                    rollButton.setOnAction(_ -> {
                        infoTab.throwDie(1, 20, character.getSavingThrowModifier(index).get(), false, false,
                        character.getParalyzed().get() || character.getPetrified().get() || character.getStunned().get() || character.getUnconscious().get(),
                        index);
                    });
                case 1 -> // Dexterity saving throw
                    rollButton.setOnAction(_ -> {
                        infoTab.throwDie(1, 20, character.getSavingThrowModifier(index).get(), false, false,
                        character.getParalyzed().get() || character.getPetrified().get() || character.getStunned().get() || character.getUnconscious().get() || character.getRestrained().get(),
                        index);
                    });
                default -> 
                    rollButton.setOnAction(_ -> {
                        infoTab.throwDie(1, 20, character.getSavingThrowModifier(index).get(), false, false, index);
                    });
            }
            savingThrowsArea.add(rollButton, 2, index); // Column 2, Row i
        }
    }

    // Helper method to get translations
    private String getTranslation(String key) {
        return TranslationManager.getTranslation(key);
    }

    private String[] getStrings(String... key) {
        return GroupManager.getInstance().getStrings(key);
    }

    private int rollFourDropLowest() {
        return ThrowManager.getInstance().rollFourDropLowest();
    }
}