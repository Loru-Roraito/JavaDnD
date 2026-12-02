package com.dnd;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.dnd.backend.GameCharacter;
import com.dnd.backend.GroupManager;
import com.dnd.content.CustomContent;
import com.dnd.frontend.Dialogs;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.ViewModel;
import com.dnd.frontend.content.ContentTab;
import com.dnd.frontend.language.Constants;
import com.dnd.frontend.language.DescriptionManager;
import com.dnd.frontend.language.Glossary;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tabs.CharacterTab;
import com.dnd.frontend.tooltip.DefinitionTabs;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

/**
 * JavaFX App
 */
public class App extends Application {

    private static TabPane mainTabPane;

    @Override
    public void start(Stage stage) throws IOException {
        String language = showLanguageDialog();
        if (language == null) {
            Platform.exit();
            return;
        }
        
        TranslationManager.initialize(language); // Change the language (relevant files need to be present in resources)
        Glossary.initialize(language);
        DescriptionManager.initialize(language);
        Constants.initialize(language);
        CustomContent.migrate(); // custom files saved by older versions
        CustomContent.reloadAll();
        BorderPane root = new BorderPane();

        // Initialize the TabPane
        initializeTabPane(stage);

        // Set the TabPane as the center of the layout
        root.setCenter(mainTabPane);

        // Initialize and set the scene
        initializeScene(stage, root);
        
        // Set up window close handler
        stage.setOnCloseRequest(event -> {
            if (!checkUnsavedChanges(mainTabPane)) {
                event.consume(); // Cancel the close if user cancels or save fails
            }
        });

        stage.show();
    }
    
    private boolean checkUnsavedChanges(TabPane mainTabPane) {
        // Find all CharacterTab instances with unsaved changes
        List<CharacterTab> unsavedTabs = new ArrayList<>();
        
        for (Tab tab : mainTabPane.getTabs()) {
            if (tab instanceof CharacterTab characterTab && characterTab.isClosable()) {
                if (!characterTab.isSaved()) {
                    unsavedTabs.add(characterTab);
                }
            }
        }
        
        if (unsavedTabs.isEmpty()) {
            return true; // No unsaved changes, allow close
        }
        
        return switch (Dialogs.askUnsaved("WARNING_MULTIPLE_UNSAVED", "SAVE_ALL_BEFORE_CLOSING", "SAVE_ALL")) {
            case SAVE -> unsavedTabs.stream().allMatch(CharacterTab::saveCharacter); // stops at the first failed save
            case DONT_SAVE -> true;
            case CANCEL -> false;
        };
    }

    private void initializeTabPane(Stage stage) {
        mainTabPane = new TabPane();
        mainTabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.ALL_TABS); // Enable closable tabs
        DefinitionTabs.setTabPane(mainTabPane); // definitions (F key, links) open as tabs here

        // Add the generator tab
        CharacterTab generatorTab = new CharacterTab("GENERATOR_WINDOW", stage, mainTabPane);
        ViewModel character = new ViewModel(new GameCharacter(), stage, generatorTab);
        generatorTab.createSubTabPane(character);
        mainTabPane.getTabs().add(generatorTab);
        mainTabPane.getTabs().add(new ContentTab()); // custom items, classes, spells, translations...
        mainTabPane.getSelectionModel().select(generatorTab);
    }

    private void initializeScene(Stage stage, BorderPane root) {
        // Get screen dimensions
        javafx.stage.Screen screen = javafx.stage.Screen.getPrimary();
        javafx.geometry.Rectangle2D bounds = screen.getVisualBounds();

        // Give the scene an explicit size: otherwise it takes the preferred size of its content,
        // which can be larger than the screen when the window is restored from maximized.
        Scene scene = new Scene(root, bounds.getWidth() * 0.9, bounds.getHeight() * 0.9);
        Layouts.applyStyle(scene); // stylesheet + font size that fits the screen

        stage.setTitle(TranslationManager.getTranslation("MAIN_TITLE"));
        stage.setScene(scene);

        // Below this the panels get too cramped to be usable
        stage.setMinWidth(Math.min(1024, bounds.getWidth()));
        stage.setMinHeight(Math.min(640, bounds.getHeight()));

        stage.setMaximized(true);
    }

    public static void main(String[] args) {
        launch();
    }

    private String showLanguageDialog() {
        Alert alert = new Alert(Alert.AlertType.NONE);
        alert.setTitle("Language / Lingua");
        alert.setHeaderText("Select your language / Seleziona la lingua");
        
        for (String language : GroupManager.getInstance().getStrings("languages")) {
            ButtonType buttonType = new ButtonType(language);
            alert.getButtonTypes().add(buttonType);
        }
        ButtonType cancelButton = new ButtonType("", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().add(cancelButton);
    
        // Hide the cancel button so only the X on the title bar works
        alert.getDialogPane().lookupButton(cancelButton).setVisible(false);
        alert.getDialogPane().lookupButton(cancelButton).setManaged(false);
        
        Optional<ButtonType> result = alert.showAndWait();
    
        if (result.isEmpty() || result.get() == cancelButton) {
            return null;
        }
        return GroupManager.getInstance().getString("languages", result.get().getText());
    }
}