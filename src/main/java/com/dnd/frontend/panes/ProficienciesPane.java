package com.dnd.frontend.panes;

import java.util.Arrays;
import java.util.List;

import com.dnd.backend.GroupManager;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.ViewModel;
import com.dnd.frontend.language.DefinitionManager;
import com.dnd.frontend.language.DescriptionManager;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.dnd.frontend.tooltip.TooltipLabel;
import com.dnd.frontend.tooltip.TooltipTitledPane;
import com.dnd.utils.items.Trait;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

public class ProficienciesPane extends GridPane {

    private final TabPane mainTabPane;
    private final String[] choiceArrays;
    private final List<TooltipComboBox> choiceComboBoxes;
    private final ViewModel character;
    private final VBox proficienciesBox = new VBox(5);

    public ProficienciesPane(ViewModel character, TabPane mainTabPane) {
        getStyleClass().add("grid-pane");

        Layouts.percentColumns(this, 100); // everything takes the full width of the panel

        this.character = character;
        this.choiceComboBoxes = new java.util.ArrayList<>();
        this.mainTabPane = mainTabPane;

        choiceArrays = getStrings("sets");

        TooltipLabel languages = new TooltipLabel(getTranslation("LANGUAGES") + ":", getTranslation("LANGUAGES"), mainTabPane);
        add(languages, 0, 0);
        languages.getStyleClass().add("bold-label");

        // TODO: spaces
        TooltipLabel common = new TooltipLabel("   " + getTranslation("COMMON_LANGUAGE"), getTranslation("COMMON_LANGUAGE"), mainTabPane);
        add(common, 0, 1);

        TooltipComboBox languageOne = new TooltipComboBox(character.getSelectableLanguages(), mainTabPane);
        add(languageOne, 0, 2);
        add(languageOne.getLabel(), 0, 2);
        languageOne.valueProperty().bindBidirectional(character.getLanguageOne());
        languageOne.disableProperty().bind(character.isEditing().not());

        TooltipComboBox languageTwo = new TooltipComboBox(character.getSelectableLanguages(), mainTabPane);
        add(languageTwo, 0, 3);
        add(languageTwo.getLabel(), 0, 3);
        languageTwo.valueProperty().bindBidirectional(character.getLanguageTwo());
        languageTwo.disableProperty().bind(character.isEditing().not());

        TextFlow proficienciesFlow = new TextFlow();

        Runnable updateProficiencies = () -> {
            proficienciesFlow.getChildren().clear();
            proficienciesBox.getChildren().clear();
            updateProficienciesBox(proficienciesFlow, character.getWeaponProficiencies());

            ObservableList<String> armorProficiencies = character.getArmorProficiencies();
            if (!armorProficiencies.isEmpty()) {
                if (!proficienciesFlow.getChildren().isEmpty()) {
                    proficienciesFlow.getChildren().add(new Text("\n\n"));
                }
                updateProficienciesBox(proficienciesFlow, armorProficiencies);
            }

            ObservableList<String> toolProficiencies = character.getToolProficiencies();
            if (!toolProficiencies.isEmpty()) {
                // Check if there is at least one proficiency that is NOT a group/set name
                Boolean hasNonArray = toolProficiencies.stream()
                        .anyMatch(name -> !Arrays.asList(choiceArrays).contains(name));
                if (hasNonArray) {
                    if (!proficienciesFlow.getChildren().isEmpty()) {
                        proficienciesFlow.getChildren().add(new Text("\n\n"));
                    }
                }
                updateProficienciesBox(proficienciesFlow, toolProficiencies);
            }
        };

        character.getWeaponProficiencies().addListener((ListChangeListener<String>) _ -> {
            updateProficiencies.run();
        });
        character.getArmorProficiencies().addListener((ListChangeListener<String>) _ -> {
            updateProficiencies.run();
        });
        character.getToolProficiencies().addListener((ListChangeListener<String>) _ -> {
            updateProficiencies.run();
        });
        updateProficiencies.run();

        GridPane proficienciesGridPane = new GridPane();
        proficienciesGridPane.add(proficienciesFlow, 0, 0);
        proficienciesGridPane.setPadding(new Insets(0));

        ScrollPane proficienciesScroll = new ScrollPane(proficienciesGridPane);
        proficienciesScroll.setFitToWidth(true);
        proficienciesScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        TooltipTitledPane proficienciesPane = new TooltipTitledPane(getTranslation("PROFICIENCIES"), proficienciesScroll);
        add(proficienciesPane, 0, 4);

        proficienciesGridPane.add(proficienciesBox, 0, 1);

        GridPane masteryGrid = new GridPane();
        add (masteryGrid, 0, 5);
        TooltipLabel masteryLabel = new TooltipLabel(getTranslation("WEAPON_MASTERY") + ":", getTranslation("WEAPON_MASTERY"), mainTabPane);
        masteryLabel.getStyleClass().add("bold-label");
        masteryGrid.add(masteryLabel, 0, 0);
        Runnable showMasteries = () -> {
            if (character.getAvailableWeaponMasteries().get() > 0) {
                masteryLabel.setManaged(true);
                masteryLabel.setVisible(true);
            } else {
                masteryLabel.setManaged(false);
                masteryLabel.setVisible(false);
            }
        };
        character.getAvailableWeaponMasteries().addListener((_) -> showMasteries.run());
        showMasteries.run();

        IntegerProperty changedMastery = new SimpleIntegerProperty(-1);
        final StringProperty oldMastery = new SimpleStringProperty("");
        Runnable resetMastery = () -> {
                changedMastery.set(-1);
                oldMastery.set("");
        };
        character.isEditing().addListener((_) -> resetMastery.run());
        character.isLongResting().addListener((_) -> resetMastery.run());

        for (int i = 0; i < character.getMaxWeaponMasteries(); i++) {
            int index = i;
            TooltipComboBox masteryComboBox = new TooltipComboBox(character.getSelectableWeaponMasteries(), mainTabPane);
            masteryComboBox.valueProperty().bindBidirectional(character.getWeaponMastery(i));

            Runnable enableMastery = () -> {
                if ((character.isEditing().get() || character.isLongResting().get()) && (changedMastery.get() == -1 || index == changedMastery.get())) {
                    masteryComboBox.setDisable(false);
                } else {
                    masteryComboBox.setDisable(true);
                }
                if (index < character.getAvailableWeaponMasteries().get() && !masteryComboBox.isDisabled()) {
                    masteryComboBox.setManaged(true);
                    masteryComboBox.setVisible(true);
                } else {
                    masteryComboBox.setManaged(false);
                    masteryComboBox.setVisible(false);
                }
            };
            character.isEditing().addListener((_) -> enableMastery.run());
            character.isLongResting().addListener((_) -> enableMastery.run());
            changedMastery.addListener((_) -> enableMastery.run());
            enableMastery.run();
            masteryComboBox.valueProperty().addListener((_, oldVal, _) -> {
                if (!masteryComboBox.getValue().equals(oldMastery.get())) {
                    changedMastery.set(index);
                    oldMastery.set(oldVal);
                } else {
                    changedMastery.set(-1);
                    oldMastery.set("");
                }
            });

            masteryGrid.add(masteryComboBox, 0, i + 1);
            masteryGrid.add(masteryComboBox.getLabel(), 0, i + 1);

            Runnable showMastery = () -> {
            };
            character.getAvailableWeaponMasteries().addListener((_) -> showMastery.run());
            character.isEditing().addListener((_) -> showMastery.run());
            character.isLongResting().addListener((_) -> showMastery.run());
            showMastery.run();
        }

        TitledPane traitsPane = new TitledPane();
        
        traitsPane.setText(getTranslation("TRAITS"));
        TextFlow traitsFlow = new TextFlow();
        updateBox(traitsFlow, character.getTraits().getList());

        character.getTraits().addListener((_) -> updateBox(traitsFlow, character.getTraits().getList()));

        ScrollPane traitsScroll = new ScrollPane(traitsFlow);
        traitsScroll.setFitToWidth(true);
        traitsScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        traitsPane.setContent(traitsScroll);
        add(traitsPane, 0, 6);

        // The traits take whatever height is left in the panel and scroll inside it,
        // instead of making the whole panel scroll as well (two scrollbars side by side)
        TooltipTitledPane.stretchWhenExpanded(traitsPane);
        GridPane.setVgrow(traitsPane, Priority.ALWAYS);
        traitsScroll.setPrefViewportHeight(80);

        // Add user notes TextArea
        TextArea notesArea = new TextArea();
        notesArea.setWrapText(true);
        notesArea.setScrollTop(0);
                
        // Bind to character notes property (you'll need to add this to ViewModel)
        notesArea.textProperty().bindBidirectional(character.getUserDescription());
        
        add(notesArea, 0, 7);
        notesArea.setPrefRowCount(4);
    }

    private void updateProficienciesBox(TextFlow textFlow, List<String> properties) {
        for (TooltipComboBox comboBox : choiceComboBoxes) {
            getChildren().remove(comboBox);
            getChildren().remove(comboBox.getLabel());
        }
        choiceComboBoxes.clear();

        Boolean isFirstLine = true;
        for (String proficiency : properties) {
            if (Arrays.asList(choiceArrays).contains(proficiency)) {
                String[] items = getTranslations(getStrings("sets", proficiency));
                ObservableList<String> groupItems = FXCollections.observableArrayList(items);
                groupItems.add(0, getTranslation("RANDOM"));
                TooltipComboBox comboBox = new TooltipComboBox(groupItems, mainTabPane, character.getTotalToolProficiencies());
                choiceComboBoxes.add(comboBox);

                comboBox.disableProperty().bind(character.isEditing().not());

                int index = choiceComboBoxes.size();
                proficienciesBox.getChildren().add(comboBox);
                proficienciesBox.getChildren().add(comboBox.getLabel());

                comboBox.valueProperty().addListener((_, _, newVal) -> {
                    character.getChoiceToolProficiency(index - 1).setName(newVal);
                });

                character.getChoiceToolProficiency(index - 1).getNameProperty().addListener((newVal) -> {
                    comboBox.setValue(newVal);
                });

                comboBox.setValue(character.getChoiceToolProficiency(index - 1).getName());

            } else {
                if (isFirstLine) {
                    isFirstLine = false;
                } else {
                    textFlow.getChildren().add(new Text("\n"));
                }
                Text wordText = new Text(getTranslation(proficiency));
                textFlow.getChildren().add(wordText);
            }
        }
    }

    private void updateBox(TextFlow textFlow, Iterable<Trait> properties) {
        textFlow.getChildren().clear();
        Boolean isFirstLine = true;
        for (Trait property : properties) {
            if (isFirstLine) {
                isFirstLine = false;
            } else {
                textFlow.getChildren().add(new Text("\n\n"));
            }
            String name = property.getName();
            String text = getTraitDescription(name);
            Text wordText = new Text(getTranslation(name) + ":");
            wordText.setStyle("-fx-font-weight: bold; -fx-font-size: 1.5em;");
            textFlow.getChildren().add(wordText);

            if (property.getDamage().get() > 0) {
                textFlow.getChildren().add(new Text("\n"));
                Text damage = new Text(getTranslation("POWER") + ": " + property.getDamage().get());
                textFlow.getChildren().add(damage);
                property.getDamage().addListener((_) -> damage.setText(getTranslation("POWER") + ": " + property.getDamage().get()));
            }

            if (property.getCharge().get() >= 0) {
                textFlow.getChildren().add(new Text("\n"));
                Button charges = new Button();
                textFlow.getChildren().add(charges);
                Runnable updateChargesText = () -> {
                    charges.setText(getTranslation("USES") + ": " + property.getChargesLeft().get() + "/" + property.getCharge().get());
                };
                updateChargesText.run();
                charges.setOnAction(e -> {
                    if (property.getChargesLeft().get() > 0) {
                        property.getChargesLeft().set(property.getChargesLeft().get() - 1);
                    }
                });
                property.getChargesLeft().addListener((_) -> updateChargesText.run());
                property.getCharge().addListener((_) -> updateChargesText.run());

                Runnable updateChargesEnabled = () -> {
                    charges.setDisable(property.getChargesLeft().get() <= 0 || character.isEditing().get());
                };
                updateChargesEnabled.run();
                property.getChargesLeft().addListener((_) -> updateChargesEnabled.run());
                character.isEditing().addListener((_) -> updateChargesEnabled.run());
            }

            textFlow.getChildren().add(new Text("\n "));
            DefinitionManager.fillTextFlow(textFlow, text, mainTabPane, "");
        }
    }

    // Helper method to get translations
    private String getTraitDescription(String key) {
        return DescriptionManager.getTraitDescription(key);
    }

    // Helper method to get translations
    private String getTranslation(String key) {
        return TranslationManager.getTranslation(key);
    }

    private String[] getStrings(String... key) {
        return GroupManager.getInstance().getStrings(key);
    }

    private String[] getTranslations(String[] key) {
        return TranslationManager.getTranslations(key);
    }
}