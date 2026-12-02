package com.dnd.frontend.panes;

import com.dnd.backend.GameCharacter;
import com.dnd.frontend.NumericFields;
import com.dnd.frontend.ViewModel;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tabs.InfoTab;
import com.dnd.frontend.tooltip.TooltipLabel;
import com.dnd.utils.Numbers;
import com.dnd.utils.observables.ObservableInteger;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

public class HealthPane extends GridPane {
    ViewModel character;
    TextField hpCustom = new TextField();
    Label hpMedium = new Label();
    Label hpRandom = new Label();
    public HealthPane(ViewModel character, TabPane mainTabPane, InfoTab infoTab) {
        this.character = character;
        getStyleClass().add("grid-pane");

        HBox healthBox = new HBox(5);
        healthBox.setAlignment(Pos.CENTER_LEFT); // keep labels on the same line as their fields
        TooltipLabel hpLabel = new TooltipLabel(getTranslation("HIT_POINTS") + ": ", getTranslation("HIT_POINTS"), mainTabPane);
        healthBox.getChildren().add(hpLabel);
        add(healthBox, 0, 0, 4, 1);

        TextField currentHp = new TextField();
        healthBox.getChildren().add(currentHp);
        currentHp.setTextFormatter(NumericFields.digits());
        currentHp.textProperty().addListener((_, _, newVal) -> {
            if (!newVal.isEmpty()) {
                character.getCurrentHealthShown().set(newVal);
            }
        });
        currentHp.setOnAction(_ -> {
            if (currentHp.getText().isEmpty()) {
                character.getCurrentHealthShown().set("0");
            }
        });
        character.getCurrentHealthShown().addListener(_ -> {
            currentHp.setText(character.getCurrentHealthShown().get());
        });
        currentHp.setText(character.getCurrentHealthShown().get());
        // Sized in characters, so it follows the font size
        currentHp.setPrefColumnCount(3);
        hpCustom.setPrefColumnCount(3);

        Label slash = new Label("/");
        healthBox.getChildren().add(slash);
        healthBox.getChildren().add(hpCustom);
        healthBox.getChildren().add(hpMedium);
        healthBox.getChildren().add(hpRandom);

        Label temporaryLabel = new TooltipLabel(getTranslation("TEMPORARY_HP") + ": ", getTranslation("TEMPORARY_HP"), mainTabPane);
        TextField temporaryHP = new TextField();
        temporaryHP.setTextFormatter(NumericFields.digits());
        temporaryHP.textProperty().addListener((_, _, newVal) -> {
            if (!newVal.isEmpty()) {
                character.getTemporaryHPShown().set(newVal);
            }
        });
        temporaryHP.setOnAction(_ -> {
            if (temporaryHP.getText().isEmpty()) {
                character.getTemporaryHPShown().set("0");
            }
        });
        character.getTemporaryHPShown().addListener(_ -> {
            temporaryHP.setText(character.getTemporaryHPShown().get());
        });
        temporaryHP.setText(character.getTemporaryHPShown().get());
        temporaryHP.setPrefColumnCount(3);
        HBox temporaryBox = new HBox(5, temporaryLabel, temporaryHP);
        temporaryBox.setAlignment(Pos.CENTER_LEFT);
        add(temporaryBox, 0, 1, 4, 1); // Span across 4 columns

        int[] hitDies = {6, 8, 10, 12};
        HBox hitDieBox = new HBox(5);
        for (int i = 0; i < 4; i++) {
            int index = i;
            Button button = new Button();

            Runnable updateButtonText = () -> {
                String text = character.getAvailableHitDie(index).get() + "/" + character.getMaximumHitDie(index).get() + " d" + hitDies[index];
                button.setText(text);
                if (character.getMaximumHitDie(index).get() == 0) {
                    button.setVisible(false);
                    button.setManaged(false);
                } else {
                    button.setVisible(true);
                    button.setManaged(true);
                }
            };

            Runnable updateButton = () -> {
                if (character.isShortResting().get() && character.getAvailableHitDie(index).get() > 0) {
                    button.setDisable(false);
                } else {
                    button.setDisable(true);
                }
            };
            character.isShortResting().addListener(_ -> updateButton.run());
            character.getAvailableHitDie(index).addListener(_ -> updateButton.run());
            updateButton.run();
            
            button.setOnAction(_ -> {
                if (character.getAvailableHitDie(index).get() <= 0) {
                    return;
                }
                character.getAvailableHitDie(index).set(character.getAvailableHitDie(index).get() - 1);
                int result = Math.max(1, infoTab.throwDie(1, hitDies[index], character.getAbilityModifier(GameCharacter.CON).get(), false, false, GameCharacter.CON));
                character.getCurrentHealth().set(character.getCurrentHealth().get() + result);
            });

            updateButtonText.run();
            character.getAvailableHitDie(i).addListener(_ -> updateButtonText.run());
            character.getMaximumHitDie(i).addListener(_ -> updateButtonText.run());

            hitDieBox.getChildren().add(button);
        }
        add(hitDieBox, 0, 2, 4, 1); // Span across 4 columns
        
        TooltipLabel initiativeLabel = new TooltipLabel(getTranslation("INITIATIVE_BONUS") + ":", getTranslation("INITIATIVE_BONUS"), mainTabPane);

        Button initiativeButton = new Button(String.valueOf(character.getInitiativeBonus().get()));
        character.getInitiativeBonus().addListener(_ -> {
            initiativeButton.setText(String.valueOf(character.getInitiativeBonus().get()));
        });
        
        // Add a listener to the button to roll
        initiativeButton.setOnAction(_ -> {
            infoTab.throwDie(1, 20, character.getInitiativeBonus().get(), character.getInvisible().get(), !character.getIncapacitated().get(), -1);
        });
        // Label and button in one row box, like the other rows (in separate grid cells the button overlapped the label)
        HBox initiativeBox = new HBox(5, initiativeLabel, initiativeButton);
        initiativeBox.setAlignment(Pos.CENTER_LEFT);
        add(initiativeBox, 0, 3, 4, 1);

        TooltipLabel passivePerception = new TooltipLabel("", getTranslation("PASSIVE_PERCEPTION"), mainTabPane);
        Runnable updatePassivePerception = () -> {
            passivePerception.textProperty().set(
                getTranslation("PASSIVE_PERCEPTION") + ": " + character.getPassivePerception().get()
            );
        };
        updatePassivePerception.run();
        character.getPassivePerception().addListener(_ -> updatePassivePerception.run());
        add(passivePerception, 0, 4); // Add the label to the GridPane

        TooltipLabel armorClass = new TooltipLabel("", getTranslation("ARMOR_CLASS"), mainTabPane);
        Runnable updateArmorClass = () -> {
            armorClass.textProperty().set(
                getTranslation("ARMOR_CLASS") + ": " + character.getArmorClass().get()
            );
        };
        updateArmorClass.run();
        character.getArmorClass().addListener(_ -> updateArmorClass.run());

        add(armorClass, 0, 5); // Add the label to the GridPane
        GridPane.setColumnSpan(armorClass, 4);

        TooltipLabel proficiencyBonus = new TooltipLabel("", getTranslation("PROFICIENCY_BONUS"), mainTabPane);
        Runnable updateProficiencyBonus = () -> {
            proficiencyBonus.textProperty().set(
                getTranslation("PROFICIENCY_BONUS") + ": " + character.getProficiencyBonus().get()
            );
        };
        updateProficiencyBonus.run();
        character.getProficiencyBonus().addListener(_ -> updateProficiencyBonus.run());
        
        add(proficiencyBonus, 0, 6);
        GridPane.setColumnSpan(proficiencyBonus, 4);

        TooltipLabel heroicInspirationLabel = new TooltipLabel(getTranslation("HEROIC_INSPIRATION") + ": ", getTranslation("HEROIC_INSPIRATION"), mainTabPane);
        CheckBox heroicInspirationCheckBox = new CheckBox();
        heroicInspirationCheckBox.selectedProperty().bindBidirectional(character.getHeroicInspiration());
        HBox heroicInspirationBox = new HBox(5, heroicInspirationLabel, heroicInspirationCheckBox);
        heroicInspirationBox.setAlignment(Pos.CENTER_LEFT);
        add(heroicInspirationBox, 0, 7, 4, 1);

        generateHealthUI();
    }

    private void generateHealthUI() {
        // The field shows and edits the total HP. In CUSTOM mode health = fixed + customized + bonus,
        // so typing a total sets the customized part. (Setting the bonus here, and then writing the
        // new total back into the field, would feed back into itself.)
        hpCustom.setTextFormatter(NumericFields.digits(4));
        hpCustom.setText(String.valueOf(character.getHealth().get()));
        hpCustom.textProperty().addListener((_, _, text) -> {
            if (text.isEmpty()) {
                return; // let the user clear the field before typing a new value
            }
            int wanted = Numbers.parseIntOr(text, 0);
            character.getCustomizedHealth().set(wanted - character.getFixedHealth().get() - character.getCustomHealth().get());
        });
        character.getHealth().addListener(newVal -> {
            if (Numbers.parseIntOr(hpCustom.getText(), -1) != newVal) {
                hpCustom.setText(String.valueOf(newVal));
            }
        });
        hpCustom.disableProperty().bind(character.isEditing().not());

        hpMedium.setText(String.valueOf(character.getHealth().get()));
        character.getHealth().addListener(newVal -> {
            hpMedium.setText(String.valueOf(newVal));
        });

        Runnable updateRandomText = () -> {
            int level = character.getTotalLevel().get();
            String fixed = String.valueOf(character.getFixedHealth().get());
            if (level > 1) {
                for (ObservableInteger hitDie : character.getHitDies()) {
                    fixed += " + " + (level - 1) + "d" + hitDie.get();
                }
            }
            hpRandom.textProperty().set(
                fixed
            );
        };
        updateRandomText.run();
        character.getTotalLevel().addListener(_ -> updateRandomText.run());
        character.getFixedHealth().addListener(_ -> updateRandomText.run());
        for (ObservableInteger hitDie : character.getHitDies()) {
            hitDie.addListener(_ -> updateRandomText.run());
        }

        chooseHealthUI();
    }

    public void chooseHealthUI() {
        String healthType = character.getHealthMethod().get();
        
        if (healthType.equals("MEDIUM_HP")) {
            hpMedium.setVisible(true);
            hpMedium.setManaged(true);
        } else {
            hpMedium.setVisible(false);
            hpMedium.setManaged(false);
        }

        if (healthType.equals("RANDOM")) {
            hpRandom.setVisible(true);
            hpRandom.setManaged(true);
        } else {
            hpRandom.setVisible(false);
            hpRandom.setManaged(false);
        }

        if (healthType.equals("CUSTOM")) {
            hpCustom.setVisible(true);
            hpCustom.setManaged(true);
        } else {
            hpCustom.setVisible(false);
            hpCustom.setManaged(false);
        }
    }

    // Helper method to get translations
    private String getTranslation(String key) {
        return TranslationManager.getTranslation(key);
    }
}
