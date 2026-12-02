package com.dnd.frontend.tabs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.dnd.backend.GameCharacter;
import com.dnd.backend.SpellManager;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.ViewModel;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.dnd.frontend.tooltip.TooltipLabel;
import com.dnd.frontend.tooltip.TooltipTitledPane;
import com.dnd.utils.items.Spell;
import com.dnd.utils.observables.CustomObservableList;

import javafx.beans.binding.Bindings;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class MagicTab extends Tab {
    private final ViewModel character;
    private final TabPane mainTabPane; // Reference to the main TabPane
    private final Map<String, Integer> spellcasting = new HashMap<>();
    private boolean hasChangedSpell = false;
    private boolean changingOptionalSpell = false;
    private final int[] addableSpells;
    private Spell changingSpell;
    private Spell originalSpell = null;
    private boolean hasChangedCantrip = false;
    private boolean changingOptionalCantrip = false;
    private final int[] addableCantrips;
    private Spell changingCantrip;
    private Spell originalCantrip = null;

    public MagicTab(ViewModel character, TabPane mainTabPane, InfoTab infoTab) {
        this.character = character;
        this.mainTabPane = mainTabPane;
        setText(getTranslation("MAGIC"));

        addableSpells = new int[12];
        for (int index = 0; index < addableSpells.length; index++) {
            addableSpells[index] = 0;
        }
        addableCantrips = new int[12];
        for (int index = 0; index < addableSpells.length; index++) {
            addableCantrips[index] = 0;
        }

        GridPane gridPane = new GridPane();
        gridPane.getStyleClass().add("grid-pane");
        setContent(gridPane);
        // Four equal columns; the two header rows take what they need, the three spell rows share the rest equally
        Layouts.percentColumns(gridPane, 25, 25, 25, 25);
        for (int row = 0; row < 5; row++) {
            RowConstraints constraints = new RowConstraints();
            constraints.setValignment(VPos.CENTER);
            if (row >= 2) {
                constraints.setPercentHeight(-1);
                constraints.setVgrow(Priority.ALWAYS);
                constraints.setPrefHeight(0); // equal share, whatever the content
                constraints.setMinHeight(0);
                constraints.setValignment(VPos.TOP);
            }
            gridPane.getRowConstraints().add(constraints);
        }

        Button prepareSpellsButton = new Button(getTranslation("PREPARE_SPELLS"));
        prepareSpellsButton.setOnAction(_ -> openSpellSelectionWindow());
        gridPane.add(prepareSpellsButton, 0, 0);

        ObservableList<String> abilities = FXCollections.observableArrayList();
        TooltipComboBox ability = new TooltipComboBox(abilities, mainTabPane);
        gridPane.add(ability, 1, 0, 1, 1);
        gridPane.add(ability.getLabel(), 1, 0, 1, 1);
        ability.disableProperty().bind(Bindings.size(abilities).lessThan(2));

        Button attack = new Button(getTranslation("ATTACK_ROLL"));
        gridPane.add(attack, 2, 0);
        attack.setOnAction(_ -> {
            int index = spellcasting.get(ability.valueProperty().get());
            int abilityIndex = GameCharacter.getAbilityIndex(ability.valueProperty().get());
            infoTab.throwDie(1, 20, character.getSpellcastingAttackModifier(index).get(), false, false, abilityIndex);
        });

        StringProperty[] spellcastingAbilities = character.getSpellcastingAbilities();
        Runnable updateSpellcasting = () -> {
            spellcasting.clear();
            abilities.clear();
            for (int i = 0; i < spellcastingAbilities.length; i++) {
                if (!spellcastingAbilities[i].get().equals("NONE") && !spellcastingAbilities[i].get().equals("") && !spellcasting.containsKey(spellcastingAbilities[i].get())) {
                    spellcasting.put(spellcastingAbilities[i].get(), i);
                    abilities.add(spellcastingAbilities[i].get());
                }
            }
            ability.setValue("");
            ability.updateCombinedItems();
            ability.getSelectionModel().select(0);
        };
        for (StringProperty spellcastingAbility : spellcastingAbilities) {
            spellcastingAbility.addListener((newVal, _, _) -> {
                updateSpellcasting.run();
            });
        }
        updateSpellcasting.run();

        TooltipLabel attackLabel = new TooltipLabel(getTranslation("ATTACK_MODIFIER"), mainTabPane);
        gridPane.add(attackLabel, 1, 1, 2, 1);

        TooltipLabel saveDCLabel = new TooltipLabel(getTranslation("DC"), mainTabPane);
        gridPane.add(saveDCLabel, 0, 1);

        Runnable updateValues = () -> {
            if (spellcasting.get(ability.valueProperty().get()) != null){
                int index = spellcasting.get(ability.valueProperty().get());
                attackLabel.setText(getTranslation("ATTACK_MODIFIER") + ": " + character.getSpellcastingAttackModifier(index).get());
                saveDCLabel.setText(getTranslation("DC") + ": " + character.getSpellcastingSaveDC(index).get());
                attack.setVisible(true);
            } else {
                attackLabel.setText("");
                saveDCLabel.setText("");
                attack.setVisible(false);
            }
        };
        ability.valueProperty().addListener((_, _, _) -> updateValues.run());
        for (int i = 0; i < spellcastingAbilities.length; i++) {
            character.getSpellcastingAttackModifier(i).addListener(_ -> updateValues.run());
            character.getSpellcastingSaveDC(i).addListener(_ -> updateValues.run());
        }
        updateValues.run();

        VBox cantripsBox = new VBox(5);
        TooltipTitledPane cantripsPane = new TooltipTitledPane(getTranslation("CANTRIPS"), scrolling(cantripsBox));
        gridPane.add(cantripsPane, 0, 2, 1, 3); // cantrips take the whole first column, next to the 3x3 spell levels
        Layouts.fillCell(cantripsPane);

        VBox[] levelBoxes = new VBox[9];
        for (int i = 0; i < 9; i++) {
            int index = i;
            TooltipLabel titleLabel = new TooltipLabel(getTranslation("LEVEL") + " " + (index + 1), mainTabPane);
            HBox customHeader = new HBox(5);
            customHeader.getChildren().add(titleLabel);
            // Spacer to push checkboxes to the right
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            customHeader.getChildren().add(spacer);
            HBox checkBoxes = new HBox(5);
            customHeader.getChildren().add(checkBoxes);

            Runnable updateSpellSlots = () -> {
                checkBoxes.getChildren().clear();
                for (int j = 0; j < character.getSpellSlot(index).get(); j++) {
                    CheckBox spellLevel = new CheckBox();
                    checkBoxes.getChildren().add(spellLevel);

                    int newIndex = j;
                    Runnable updateAvailableSlots = () -> {
                        if (character.getAvailableSpellSlot(index).get() > newIndex) {
                            spellLevel.setSelected(true);
                        } else {
                            spellLevel.setSelected(false);
                        }
                    };
                    character.getAvailableSpellSlot(index).addListener(_ -> {
                        updateAvailableSlots.run();
                    });
                    updateAvailableSlots.run();

                    spellLevel.setOnAction(_ -> {
                        if (spellLevel.isSelected()) {
                            character.getAvailableSpellSlot(index).set(character.getAvailableSpellSlot(index).get() + 1);
                        } else {
                            character.getAvailableSpellSlot(index).set(character.getAvailableSpellSlot(index).get() - 1);
                        }
                    });
                }
            };
            character.getSpellSlot(index).addListener(_ -> {
                updateSpellSlots.run();
            });
            updateSpellSlots.run();

            VBox levelBox = new VBox(5);
            levelBoxes[index] = levelBox;
            TooltipTitledPane levelPane = new TooltipTitledPane("", scrolling(levelBox));
            Layouts.fillCell(levelPane);
            customHeader.setAlignment(Pos.CENTER_LEFT);
            // keep the slot checkboxes at the right edge of the title bar
            customHeader.prefWidthProperty().bind(levelPane.widthProperty().subtract(40));
            levelPane.setGraphic(customHeader);
            gridPane.add(levelPane, 1 + index / 3, 2 + index % 3);
        }

        Runnable updateCantrips = () -> {
            cantripsBox.getChildren().clear();
            for (int i = 0; i < character.getSelectableCantrips().size(); i++) {
                CustomObservableList<Spell> cantrips = character.getCantrips(i);
                for (Spell cantrip : cantrips.getList()) {
                    TooltipLabel cantripLabel = new TooltipLabel(cantrip, mainTabPane);
                    cantripsBox.getChildren().add(cantripLabel);
                }
            }
        };
        for (int i = 0; i < character.getSelectableCantrips().size(); i++) {
            character.getCantrips(i).addListener(_ -> {
                updateCantrips.run();
            });
        }

        Runnable updateSpells = () -> {
            for (int i = 0; i < 9; i++) {
                levelBoxes[i].getChildren().clear();
            }
            for (int i = 0; i < character.getSelectableSpells().size(); i++) {
                CustomObservableList<Spell> spells = character.getSpells(i);
                for (Spell spell : spells.getList()) {
                    int spellLevel = getSpellInt(spell.getName(), "level");
                    VBox levelBox = levelBoxes[spellLevel - 1];

                    TooltipLabel spellLabel = new TooltipLabel(spell, mainTabPane);
                    levelBox.getChildren().add(spellLabel);
                }
            }
        };
        for (int i = 0; i < character.getSelectableSpells().size(); i++) {
            character.getSpells(i).addListener(_ -> {
                updateSpells.run();
            });
        }

        updateCantrips.run();
        updateSpells.run();

        character.isLevelingUp().addListener((_, _, _) -> {
            hasChangedSpell = false;
            for (int index = 0; index < addableSpells.length; index++) {
                addableSpells[index] = character.getMaxSpells(index).get() - character.getSpells(index).size();
            }
            originalSpell = null;

            hasChangedCantrip = false;
            for (int index = 0; index < addableCantrips.length; index++) {
                addableCantrips[index] = character.getMaxCantrips(index).get() - character.getCantrips(index).size();
            }
            originalCantrip = null;
        });

        character.isLongResting().addListener((_, _, _) -> {
            hasChangedSpell = false;
            for (int index = 0; index < addableSpells.length; index++) {
                addableSpells[index] = 0;
            }
            originalSpell = null;

            hasChangedCantrip = false;
            for (int index = 0; index < addableCantrips.length; index++) {
                addableCantrips[index] = 0;
            }
            originalCantrip = null;
        });
    }

    private void openSpellSelectionWindow() {
        Stage spellStage = new Stage();
        spellStage.setTitle(getTranslation("PREPARE_SPELLS"));

        // Make it modal - blocks interaction with parent window
        spellStage.initModality(Modality.APPLICATION_MODAL);

        // Get the parent window to set as owner
        Stage parentStage = (Stage) getTabPane().getScene().getWindow();
        spellStage.initOwner(parentStage);

        VBox spellLayout = new VBox(5);
        ScrollPane spellScroll = new ScrollPane(spellLayout);
        spellScroll.setFitToWidth(true);
        Scene spellScene = new Scene(spellScroll, 400, 600);
        Layouts.applyStyle(spellScene);
        spellStage.setScene(spellScene);

        VBox cantripsGrid = new VBox(5);
        TooltipTitledPane cantripsPane = new TooltipTitledPane(getTranslation("CANTRIPS"), cantripsGrid);
        spellLayout.getChildren().add(cantripsPane);

        VBox[] levelGrids = new VBox[9];
        for (int i = 0; i < 9; i++) {
            VBox levelGrid = new VBox(5);
            levelGrids[i] = levelGrid;
            TooltipTitledPane levelPane = new TooltipTitledPane(getTranslation("LEVEL") + " " + (i + 1), levelGrid);
            spellLayout.getChildren().add(levelPane);
        }

        CustomObservableList<CustomObservableList<Spell>> availablesCantrips = character.getSelectableCantrips();
        CustomObservableList<CustomObservableList<Spell>> availablesSpells = character.getSelectableSpells();

        for (int index = 0; index < availablesCantrips.size(); index++) {
            CustomObservableList<Spell> cantrips = character.getCantrips(index);
            CustomObservableList<Spell> spells = character.getSpells(index);
            int finalIndex = index;

            CustomObservableList<Spell> selectableCantrips = availablesCantrips.getList().get(index);
            List<Spell> newCantrips = new ArrayList<>();
            for (int i = 0; i < selectableCantrips.size(); i++) {
                Spell cantrip = selectableCantrips.getList().get(i);
                CheckBox cantripCheckBox = new CheckBox();
                TooltipLabel cantripLabel = new TooltipLabel(cantrip, mainTabPane);
                for (int j = 0; j < availablesCantrips.size(); j++) {
                    if (j != index) {
                        for (Spell availableCantrip : availablesCantrips.getList().get(j).getList()) {
                            if (availableCantrip.getNominative().equals(cantrip.getNominative())) {
                                cantripLabel.setText(cantrip.getName() + " (" + character.getClasse(index).get() + ")");
                                break;
                            }
                        }
                    }
                }
                for (Spell myCantrip : cantrips.getList()) {
                    if (myCantrip.equals(cantrip)) {
                        cantripCheckBox.setSelected(true);
                        break;
                    }
                }
                cantripCheckBox.setOnAction(_ -> {
                    if (cantripCheckBox.isSelected()) {
                        addableCantrips[finalIndex] --;
                        if (cantrip.getLimited() && addableCantrips[finalIndex] <= 0 && originalCantrip != null && !changingOptionalCantrip) {
                            if (cantrip != changingCantrip) {
                                changingCantrip = cantrip;
                            }
                            if (cantrip == originalCantrip) {
                                hasChangedCantrip = false;
                                originalCantrip = null;
                            }
                        } else if (cantrip == originalCantrip) {
                            newCantrips.add(originalCantrip);
                            changingOptionalCantrip = false;
                            originalCantrip = null;
                            hasChangedCantrip = false;
                        } else {
                            newCantrips.add(cantrip);
                            changingOptionalCantrip = false;
                        }
                        cantrips.add(cantrip);
                    } else {
                        addableCantrips[finalIndex] ++;
                        if (cantrip.getLimited() && !newCantrips.contains(cantrip)) {
                            if (originalCantrip == null) {
                                originalCantrip = cantrip;
                            }
                            hasChangedCantrip = true;
                        } else {
                            changingOptionalCantrip = true;
                        }
                        if (newCantrips.contains(cantrip)) {
                            newCantrips.remove(cantrip);
                        }
                        for (Spell myCantrip : cantrips.getList()) {
                            if (myCantrip.equals(cantrip)) {
                                cantrips.remove(myCantrip);
                                break;
                            }
                        }
                    }
                });

                Runnable updateCantripDisable = () -> {
                    if (character.getMaxCantrips(finalIndex).get() <= cantrips.size() && !cantripCheckBox.isSelected()) {
                        cantripCheckBox.setDisable(true);
                    } else if (addableCantrips[finalIndex] > 0 && !cantripCheckBox.isSelected()) {
                        cantripCheckBox.setDisable(false);
                    } else if (character.isEditing().get() || (newCantrips.contains(cantrip) && cantripCheckBox.isSelected())) {
                        cantripCheckBox.setDisable(false);
                    } else if (cantrip.getPrepare().equals("LONG_REST") && character.isLongResting().get()
                        && (!cantrip.getLimited() || !hasChangedCantrip || cantrip == changingCantrip)) {
                        cantripCheckBox.setDisable(false);
                    } else if (cantrip.getPrepare().equals("LEVEL_UP") && character.areLevelingUp().get() == finalIndex
                        && (!cantrip.getLimited() || !hasChangedCantrip || cantrip == changingCantrip)) {
                        cantripCheckBox.setDisable(false);
                    } else {
                        cantripCheckBox.setDisable(true);
                    }
                };
                updateCantripDisable.run();
                character.getMaxCantrips(index).addListener(_ -> updateCantripDisable.run());
                character.getCantrips(index).addListener(_ -> updateCantripDisable.run());

                HBox cantripHBox = new HBox(5);
                cantripHBox.getChildren().addAll(cantripCheckBox, cantripLabel);

                cantripsGrid.getChildren().add(cantripHBox);
            }

            CustomObservableList<Spell> selectableSpells = availablesSpells.getList().get(index);
            List<Spell> newSpells = new ArrayList<>();
            for (int i = 0; i < selectableSpells.size(); i++) {
                Spell spell = selectableSpells.getList().get(i);
                int spellLevel = spell.getLevel();
                VBox levelGrid = levelGrids[spellLevel - 1];

                CheckBox spellCheckBox = new CheckBox();
                TooltipLabel spellLabel = new TooltipLabel(spell, mainTabPane);
                for (int j = 0; j < availablesSpells.size(); j++) {
                    if (j != index) {
                        for (Spell availableSpell : availablesSpells.getList().get(j).getList()) {
                            if (availableSpell.getNominative().equals(spell.getNominative())) {
                                spellLabel.setText(spell.getName() + " (" + character.getClasse(index).get() + ")");
                                break;
                            }
                        }
                    }
                }
                for (Spell mySpell : spells.getList()) {
                    if (mySpell.equals(spell)) {
                        spellCheckBox.setSelected(true);
                        break;
                    }
                }

                // Done to manage spell change/adding. Is a bit complex as it mixes the change of spells and the addition of new ones. I may rewrite it in the future
                spellCheckBox.setOnAction(_ -> {
                    if (spellCheckBox.isSelected()) {
                        addableSpells[finalIndex]--;
                        if (spell.getLimited() && addableSpells[finalIndex] <= 0 && originalSpell != null && !changingOptionalSpell) {
                            if (spell != changingSpell) {
                                changingSpell = spell;
                            }
                            if (spell == originalSpell) {
                                originalSpell = null;
                                hasChangedSpell = false;
                            }
                        } else if (spell == originalSpell) {
                            newSpells.add(changingSpell);
                            changingOptionalSpell = false;
                            originalSpell = null;
                            hasChangedSpell = false;
                        } else {
                            newSpells.add(spell);
                            changingOptionalSpell = false;
                        }
                        spells.add(spell);
                    } else {
                        addableSpells[finalIndex]++;
                        if (spell.getLimited() && !newSpells.contains(spell)) {
                            if (originalSpell == null) {
                                originalSpell = spell;
                            }
                            hasChangedSpell = true;
                        } else {
                            changingOptionalSpell = true;
                        }
                        if (newSpells.contains(spell)) {
                            newSpells.remove(spell);
                        }
                        for (Spell mySpell : spells.getList()) {
                            if (mySpell.equals(spell)) {
                                spells.remove(mySpell);
                                break;
                            }
                        }
                    }
                });

                Runnable updateSpellDisable = () -> {
                    if (character.getMaxSpells(finalIndex).get() <= spells.size() && !spellCheckBox.isSelected()) {
                        spellCheckBox.setDisable(true);
                    } else if (addableSpells[finalIndex] > 0 && !spellCheckBox.isSelected()) {
                        spellCheckBox.setDisable(false);
                    } else if (character.isEditing().get() || (newSpells.contains(spell) && spellCheckBox.isSelected())) {
                        spellCheckBox.setDisable(false);
                    } else if (spell.getPrepare().equals("LONG_REST") && character.isLongResting().get()
                        && (!spell.getLimited() || !hasChangedSpell || spell == changingSpell)) {
                        spellCheckBox.setDisable(false);
                    } else if (spell.getPrepare().equals("LEVEL_UP") && character.areLevelingUp().get() == finalIndex
                        && (!spell.getLimited() || !hasChangedSpell || spell == changingSpell)) {
                        spellCheckBox.setDisable(false);
                    } else {
                        spellCheckBox.setDisable(true);
                    }
                };
                updateSpellDisable.run();
                character.getMaxSpells(index).addListener(_ -> updateSpellDisable.run());
                character.getSpells(index).addListener(_ -> updateSpellDisable.run());

                HBox spellHBox = new HBox(5);
                spellHBox.getChildren().addAll(spellCheckBox, spellLabel);
                levelGrid.getChildren().add(spellHBox);
            }
        }

        // Show and wait - this makes it modal
        spellStage.showAndWait();
    }

    // Helper method to get translations
    private String getTranslation(String key) {
        return TranslationManager.getTranslation(key);
    }

    private int getSpellInt(String... key) {
        return SpellManager.getInstance().getInt(key);
    }

    /** Wraps a list so it scrolls inside its panel instead of stretching the panel. */
    private static ScrollPane scrolling(Region content) {
        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setFitToWidth(true);
        return scrollPane;
    }
}
