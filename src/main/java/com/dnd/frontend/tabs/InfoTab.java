package com.dnd.frontend.tabs;

import java.util.ArrayList;
import java.util.List;

import com.dnd.backend.GameCharacter;
import com.dnd.frontend.DieToast;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.ViewModel;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.panes.AbilitiesPane;
import com.dnd.frontend.panes.ClassPane;
import com.dnd.frontend.panes.CombatPane;
import com.dnd.frontend.panes.EquipmentPane;
import com.dnd.frontend.panes.HealthPane;
import com.dnd.frontend.panes.ParametersPane;
import com.dnd.frontend.panes.ProficienciesPane;
import com.dnd.frontend.panes.SystemPane;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.dnd.frontend.tooltip.TooltipTitledPane;
import com.dnd.utils.ThrowManager;

import javafx.beans.property.StringProperty;
import javafx.scene.Cursor;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

public class InfoTab extends Tab {
    // Create a GridPane
    private final GridPane gridPane = new GridPane(); // Class-level field for the GridPane
    private final SystemPane systemPane;
    private final ViewModel character;
    private final Stage stage;
    private final Tab[] tabs;
    private final TabPane tabPane = new TabPane();
    private final int maxClasses;

    public InfoTab(ViewModel character, TabPane mainTabPane, Stage stage) {
        this.character = character;
        this.stage = stage;
        setText(getTranslation("INFO"));

        maxClasses = character.getMaxClasses();
        tabs = new Tab[maxClasses - 1];

        // Add a style class to the GridPane
        gridPane.getStyleClass().add("grid-pane");

        // Add subareas to the grid
        AbilitiesPane abilitiesPane = new AbilitiesPane(character, mainTabPane, this);
        addTitledPane("ABILITIES_AND_SKILLS", abilitiesPane, 0, 0, 4, 1);
        HealthPane healthPane = new HealthPane(character, mainTabPane, this);
        addTitledPane("HEALTH", healthPane, 0, 1, 1, 1);
        addTitledPane("PARAMETERS", new ParametersPane(character, mainTabPane), 0, 2, 2, 1);
        EquipmentPane equipmentPane = new EquipmentPane(character, mainTabPane);
        addTitledPane("EQUIPMENT", equipmentPane , 3, 3, 2, 1);
        TabPane classTabs = addClass(character, mainTabPane, 2, 1, 3, 2);
        systemPane = new SystemPane(mainTabPane, abilitiesPane, healthPane, classTabs, character, stage, this);
        addTitledPane("SYSTEM", systemPane, 4, 0, 1, 1);
        addTitledPane("PROFICIENCIES_AND_TRAITS", new ProficienciesPane(character, mainTabPane), 0, 3, 3, 1);
        addTitledPane("COMBAT", new CombatPane(mainTabPane, character, this), 1, 1, 1, 1);

        // Fixed proportions: panels keep their place and size whatever they contain,
        // and anything that doesn't fit scrolls inside its own panel.
        // Columns: abilities | health, combat | parameters | proficiencies, equipment
        // The minimum widths (in em, so they follow the font size) keep the abilities and system rows readable on small screens
        Layouts.weightedColumns(gridPane, new double[] {33, 16, 18, 33}, new double[] {45, 17, 14, 24});
        // Rows: health | combat | (class starts) | (equipment starts) | system
        // The minimums let health, combat and system show their whole content when the screen allows it
        Layouts.weightedRows(gridPane, new double[] {25, 18, 22, 23, 12}, new double[] {20.5, 13.5, 4, 4, 10});

        // Set the GridPane as the content of the tab
        setContent(gridPane);
    }

    private void addTitledPane(String title, GridPane pane, int row, int column, int rowSpan, int columnSpan) {
        // Wrap the pane in a ScrollPane
        ScrollPane scrollPane = new ScrollPane(pane);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true); // content fills the panel; it only scrolls when it really doesn't fit

        TooltipTitledPane titledPane = new TooltipTitledPane(getTranslation(title), scrollPane);
        Layouts.fillCell(titledPane);
        titledPane.setCollapsible(false);
        titledPane.setCursor(Cursor.DEFAULT);
        gridPane.add(titledPane, column, row);
        GridPane.setRowSpan(titledPane, rowSpan);
        GridPane.setColumnSpan(titledPane, columnSpan);
    }
    
    private TabPane addClass(ViewModel character, TabPane mainTabPane, int row, int column, int rowSpan, int columnSpan) {
        List<TooltipComboBox> classes = new ArrayList<>(maxClasses);

        ClassPane pane = new ClassPane(character, mainTabPane, 0, classes);
        // Wrap the pane in a ScrollPane
        ScrollPane scrollPane = new ScrollPane(pane);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);

        Tab tab = new Tab();
        tab.setClosable(false);
        Runnable updateText = () -> {
            tab.setText(getTranslation(character.getClasse(0).get()));
        };
        updateText.run();
        character.getClasse(0).addListener((_, _, newVal) -> {
            updateText.run();
        });

        tab.setContent(scrollPane);
        tabPane.getTabs().add(tab);

        Tab addTab = new Tab();
        addTab.setText("+");
        addTab.setClosable(false);

        character.isEditing().addListener((_, _, isEditing) -> {
            if (isEditing && !tabPane.getTabs().contains(addTab)) {
                tabPane.getTabs().add(addTab);
            } else if (!isEditing && tabPane.getTabs().contains(addTab)) {
                tabPane.getTabs().remove(addTab);
            }
        });

        if (character.isEditing().get()) {
            tabPane.getTabs().add(addTab);
        }

        classes.get(0).valueProperty().addListener((_, _, newVal) -> {
            if (newVal.equals("NONE")) {
                int size = tabPane.getTabs().size();
                for (int i = 1; i < maxClasses; i++) {
                    character.getClasse(i).set(getTranslation("NONE"));
                }
                if (size + 1 == character.getMaxClasses() && !tabPane.getTabs().contains(addTab) && character.isEditing().get()) {
                    tabPane.getTabs().add(addTab);
                }
            }
        });

        for (int i = 1; i < maxClasses; i++) {
            int index = i;
            ClassPane newPane = new ClassPane(character, mainTabPane, index, classes);
            // Wrap the pane in a ScrollPane
            ScrollPane newScrollPane = new ScrollPane(newPane);
            newScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            newScrollPane.setFitToWidth(true);
            newScrollPane.setFitToHeight(true);

            Tab newTab = new Tab();
            newTab.closableProperty().bind(character.isEditing());
            Runnable updateTexts = () -> {
                newTab.setText(getTranslation(character.getClasse(index).get()));
            };
            updateTexts.run();
            character.getClasse(index).addListener((_, _, newVal) -> {
                updateTexts.run();
            });

            newTab.setContent(newScrollPane);

            tabs[index - 1] = newTab;

            classes.get(index).valueProperty().addListener((_, _, newVal) -> {
                if (newVal.equals("NONE")) {
                    tabPane.getTabs().remove(newTab);
                    int size = tabPane.getTabs().size();
                    if (size + 1 == character.getMaxClasses() && !tabPane.getTabs().contains(addTab) && character.isEditing().get()) {
                        tabPane.getTabs().add(addTab);
                    }
                }
            });

            newTab.setOnClosed(_ -> {
                character.getClasse(index).set(getTranslation("NONE"));
                int size = tabPane.getTabs().size();
                if (size + 1 == character.getMaxClasses() && !tabPane.getTabs().contains(addTab) && character.isEditing().get()) {
                    tabPane.getTabs().add(addTab);
                }
            });
        }

        Layouts.fillCell(tabPane);
        gridPane.add(tabPane, column, row);
        GridPane.setRowSpan(tabPane, rowSpan);
        GridPane.setColumnSpan(tabPane, columnSpan);

        tabPane.getSelectionModel().selectedItemProperty().addListener((_, _, newVal) -> {
            int requiredLevels = 0;
            for (StringProperty classe : character.getClasses()) {
                if (classe.get().equals("RANDOM")) {
                    requiredLevels ++;
                }
            }
            if (newVal.equals(addTab) && character.getTotalLevel().get() + requiredLevels < 20 && character.getSelectableClasses().size() > 1) {
                newClass();
            } else if (newVal.equals(addTab)) {
                tabPane.getSelectionModel().select(tabPane.getTabs().size() - 2);
            }
            // TODO: eventualmente nascondere addTab quando inutilizzabile
        });

        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            if (!tabPane.getTabs().contains(t) && !character.getClasse(i + 1).get().equals("NONE")) {
                tabPane.getTabs().add(Math.min(i + 1, tabPane.getTabs().size()), t);
            }
        }

        return tabPane;
    }

    public void newClass() {
        int i;
        for (i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            if (!tabPane.getTabs().contains(t)) {
                tabPane.getTabs().add(i + 1, t);
                if (character.getClasse(i + 1).get().equals("NONE")) {
                    character.getClasse(i + 1).set("RANDOM");
                }
                break;
            }
        }
        int size = tabPane.getTabs().size();

        if (size - 1 == maxClasses) {
            tabPane.getTabs().remove(size - 1);
        }

        tabPane.getSelectionModel().select(i + 1);
    }

    // Helper method to get translations
    private String getTranslation(String key) {
        return TranslationManager.getTranslation(key);
    }

    public int throwDie(int times, int size, int bonus, boolean advantage, boolean disadvantage, boolean failState, int ability) {
        return throwDie(times, size, bonus, advantage, disadvantage, ability);
    }

    /** Rolls and shows the result. ability is the ability index the roll uses, or -1. */
    public int throwDie(int times, int size, int bonus, boolean advantage, boolean disadvantage, int ability) {
        ThrowManager dice = ThrowManager.getInstance();
        int result;
        if (size == 20 && times == 1) {
            // d20 test: exhaustion, armor without proficiency and the advantage override apply
            boolean armorPenalty = (ability == GameCharacter.STR || ability == GameCharacter.DEX)
                && !character.hasArmorProficiency().get();
            result = dice.rollD20Test(bonus, advantage, disadvantage || armorPenalty,
                character.getExhaustion().get(), systemPane.getAdvantage());
        } else {
            result = dice.throwDice(times, size, bonus, advantage, disadvantage);
        }
        DieToast.show(String.valueOf(result), stage, 2000);
        return result;
    }
}
