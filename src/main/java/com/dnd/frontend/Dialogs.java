package com.dnd.frontend;

import com.dnd.frontend.language.TranslationManager;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

public final class Dialogs {
    private Dialogs() {}

    public enum UnsavedChoice { SAVE, DONT_SAVE, CANCEL }

    /** Asks what to do with unsaved changes. Closing the dialog counts as CANCEL. */
    public static UnsavedChoice askUnsaved(String headerKey, String contentKey, String saveKey) {
        Alert alert = new Alert(Alert.AlertType.NONE);
        alert.setTitle(translate("UNSAVED_CHANGES"));
        alert.setHeaderText(translate(headerKey));
        alert.setContentText(translate(contentKey));
        alert.getDialogPane().getStylesheets().add(
            Dialogs.class.getResource("/styles.css").toExternalForm()
        );

        ButtonType save = new ButtonType(translate(saveKey));
        ButtonType dontSave = new ButtonType(translate("DONT_SAVE"));
        ButtonType cancel = new ButtonType(translate("CANCEL"), ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(save, dontSave, cancel);

        ButtonType result = alert.showAndWait().orElse(cancel);
        if (result == save) {
            return UnsavedChoice.SAVE;
        }
        if (result == dontSave) {
            return UnsavedChoice.DONT_SAVE;
        }
        return UnsavedChoice.CANCEL;
    }

    private static String translate(String key) {
        return TranslationManager.getTranslation(key);
    }
}
