package com.dnd.frontend.content;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.dnd.content.ContentType;
import com.dnd.content.CustomContent;
import com.dnd.content.CustomTexts;
import com.dnd.content.parsing.NameLookup;
import com.dnd.content.parsing.Parsed;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tooltip.TooltipComboBox;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * The common part of the editors of the "Custom content" tab:
 * <ul>
 * <li>a box to paste text from a web page, read by a parser to fill the fields;</li>
 * <li>a list of the existing elements (built-in and custom) to load, delete, or use as a template;</li>
 * <li>ID, name and description fields, then the fields of the element type ({@link #form});</li>
 * <li>the Save button.</li>
 * </ul>
 * Saving an element with a changed ID saves a copy; the original stays as it was.
 * Data the editor doesn't show (e.g. a class's subclasses) is kept as it was loaded.
 */
abstract class ElementEditor extends ScrollPane {
    protected final ContentType type;
    protected final Form form = new Form();
    protected final TextField idField = new TextField();
    protected final TextField nameField = new TextField();
    protected final TextArea descriptionArea = new TextArea();
    protected final TooltipComboBox parentChoice;
    /** Names for IDs found in pasted text or typed in lists that don't exist yet (saved as translations). */
    protected final Map<String, String> newNames = new LinkedHashMap<>();

    private final ObservableList<String> parents = FXCollections.observableArrayList();
    private final ObservableList<String> ids = FXCollections.observableArrayList();
    private final TooltipComboBox existing = new TooltipComboBox(ids);
    private final TextArea paste = new TextArea();
    private final Label status = new Label();

    protected String loadedId;
    protected String loadedParent;
    protected JsonObject loadedData = new JsonObject();
    private Set<String> loadedTraits = new HashSet<>();

    ElementEditor(ContentType type) {
        this.type = type;
        parentChoice = type.hasParent() ? new TooltipComboBox(parents) : null;

        Label language = new Label(translate("CONTENT_LANGUAGE_NOTE").replace("{0}", translate("LANGUAGE_NAME")));
        language.setWrapText(true);
        language.getStyleClass().add("hint-label");

        // Paste box
        paste.setPromptText(translate("PASTE_PROMPT"));
        paste.setWrapText(true);
        paste.setPrefRowCount(6);
        Button read = new Button(translate("FILL_FROM_TEXT"));
        read.setOnAction(_ -> readPastedText());
        Button clearPaste = new Button(translate("CLEAR_TEXT"));
        clearPaste.setOnAction(_ -> paste.clear());
        HBox pasteButtons = Layouts.row();
        pasteButtons.getChildren().addAll(read, clearPaste);
        TitledPane pastePane = new TitledPane(translate("PASTE_FROM_WEB"), new VBox(5, paste, pasteButtons));
        pastePane.setExpanded(hasParser());
        pastePane.setVisible(hasParser());
        pastePane.setManaged(hasParser());

        // Existing elements
        existing.setPromptText(translate("SELECT_ELEMENT"));
        Button load = new Button(translate("LOAD_SELECTED"));
        load.setOnAction(_ -> load());
        Button delete = new Button(translate("DELETE_SELECTED"));
        delete.setOnAction(_ -> delete());
        Button newElement = new Button(translate("NEW_ELEMENT"));
        newElement.setOnAction(_ -> {
            clearAll();
            status.setText("");
        });
        HBox selection = Layouts.row();
        if (parentChoice != null) {
            parentChoice.setPromptText(translate(type.parentType() == ContentType.CLASS ? "CLASS" : "SPECIES"));
            parentChoice.valueProperty().addListener((_, _, _) -> refreshList());
            selection.getChildren().add(parentChoice);
        }
        selection.getChildren().addAll(existing, load, delete, newElement);

        // Common fields
        idField.setPromptText(translate("ID_AUTOMATIC"));
        nameField.setPromptText(translate("NAME"));
        descriptionArea.setWrapText(true);
        descriptionArea.setPrefRowCount(5);
        form.row("NAME", nameField);
        form.row("ID", idField);

        Button save = new Button(translate("SAVE_ELEMENT"));
        save.getStyleClass().add("bold-label");
        save.setOnAction(_ -> save());
        status.setWrapText(true);

        VBox box = new VBox(10, language, pastePane, selection, form, save, status);
        box.getStyleClass().add("grid-pane");
        setContent(box);
        setFitToWidth(true);
        setPannable(true);

        CustomContent.addListener(this::refreshLists);
        refreshLists();
    }

    // --- What each editor provides ---

    /** Reads pasted text, or returns null if this type has no parser. */
    protected abstract Parsed parse(String text);

    /** Shows the data in the fields (the fields were cleared before). */
    protected abstract void fill(JsonObject data);

    /**
     * Writes the fields into the data (a copy of the loaded data, so unknown keys are kept).
     * Throws IllegalArgumentException with a message for the user if a field is wrong.
     */
    protected abstract void collect(JsonObject data, String id) throws IOException;

    /** Resets the type's own fields. */
    protected abstract void clearFields();

    /** Shows what the parser found besides the data (features, lineages...). */
    protected void fillParsed(Parsed parsed) {}

    /** Saves texts other than name and description (e.g. a spell's material). */
    protected void saveExtraTexts(String id) throws IOException {}

    /** Called after "save as a copy" changed the ID, before saving (features follow the new ID). */
    protected void rebase(String oldBase, String newBase) {}

    protected boolean hasParser() {
        return true;
    }

    protected boolean hasDescription() {
        return true;
    }

    /** The data of an existing element, or null if it doesn't exist. */
    protected JsonObject read(String id, String parent) {
        return CustomContent.get(typeOf(id), parent, id);
    }

    /** The data to write in the JSON file; null to write none (e.g. a feature with nothing but texts). */
    protected JsonObject dataToSave(JsonObject data) {
        return data;
    }

    /** The IDs offered in the list of existing elements. */
    protected List<String> listIds(String parent) {
        return CustomContent.ids(type, parent);
    }

    /** The type an existing element is stored as (feats and fighting styles share an editor). */
    protected ContentType typeOf(String id) {
        return type;
    }

    /** The type the element in the fields will be saved as. */
    protected ContentType saveType() {
        return type;
    }

    /** The ID for a new element with that name. */
    protected String defaultId(String name, String parent) {
        return CustomContent.idFor(saveType(), name);
    }

    /** Adds the description field at the current position of the form. */
    protected void addDescriptionRow() {
        form.row("DESCRIPTION", descriptionArea);
    }

    protected String parent() {
        return parentChoice == null ? null : parentChoice.getValue();
    }

    // --- Actions ---

    private void readPastedText() {
        Parsed parsed;
        try {
            parsed = parse(paste.getText());
        } catch (RuntimeException e) {
            status.setText(translate("PARSE_FAILED") + ": " + e);
            return;
        }
        if (parsed == null) {
            return;
        }
        JsonObject data = loadedData.deepCopy(); // updating a loaded element keeps what the text doesn't say
        for (Map.Entry<String, JsonElement> entry : parsed.data.entrySet()) {
            data.add(entry.getKey(), entry.getValue());
        }
        clearFields();
        fill(data);
        if (!parsed.name.isBlank()) {
            nameField.setText(parsed.name);
        }
        if (!parsed.description.isBlank() || loadedId == null) {
            descriptionArea.setText(parsed.description);
        }
        newNames.putAll(parsed.newNames);
        fillParsed(parsed);

        StringBuilder message = new StringBuilder(translate("PARSE_DONE"));
        for (String note : parsed.notes) {
            message.append("\n• ").append(note);
        }
        status.setText(message.toString());
    }

    private void load() {
        String id = existing.getValue();
        if (id == null || id.isBlank()) {
            status.setText(translate("SELECT_ELEMENT"));
            return;
        }
        String parent = parent();
        JsonObject data = read(id, parent);
        if (data == null) {
            status.setText(translate("ELEMENT_NOT_FOUND") + ": " + id);
            return;
        }
        clearAll();
        loadedData = data.deepCopy();
        loadedId = id;
        loadedParent = parent;
        idField.setText(id);
        fill(data);
        nameField.setText(CustomContent.name(id));
        descriptionArea.setText(CustomContent.description(typeOf(id), id));
        loadedTraits = CustomContent.traitIds(data);
        boolean custom = CustomContent.isCustom(typeOf(id), parent, id);
        status.setText(translate("LOADED") + " " + id + " (" + translate(custom ? "CUSTOM_ELEMENT" : "BUILT_IN_ELEMENT") + ")");
    }

    private void delete() {
        String id = existing.getValue();
        if (id == null || id.isBlank()) {
            status.setText(translate("SELECT_ELEMENT"));
            return;
        }
        ContentType elementType = typeOf(id);
        String parent = parent();
        boolean builtIn = CustomContent.isBuiltIn(elementType, parent, id);
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, translate(builtIn ? "CONFIRM_RESET" : "CONFIRM_DELETE")
            + "\n" + TranslationManager.getTranslation(id) + " (" + id + ")");
        confirm.setHeaderText(null);
        Layouts.applyStyle(confirm.getDialogPane());
        Optional<ButtonType> answer = confirm.showAndWait();
        if (answer.isEmpty() || answer.get() != ButtonType.OK) {
            return;
        }
        try {
            JsonObject data = CustomContent.get(elementType, parent, id);
            Set<String> traits = data == null ? Set.of() : CustomContent.traitIds(data);
            CustomContent.delete(elementType, parent, id);
            CustomContent.reloadAll();
            CustomContent.removeUnusedTraits(traits);
            if (id.equals(loadedId)) {
                clearAll();
            }
            status.setText(translate(builtIn ? "RESTORED_BUILT_IN" : "DELETED") + ": " + id);
        } catch (IOException | RuntimeException e) {
            status.setText(translate("FAILED_TO_DELETE") + ": " + e.getMessage());
        }
    }

    private void save() {
        try {
            String name = nameField.getText().strip();
            if (name.isEmpty()) {
                throw new IllegalArgumentException(translate("NAME_REQUIRED"));
            }
            String parent = parent();
            if (type.hasParent() && (parent == null || parent.isBlank())) {
                throw new IllegalArgumentException(translate("PARENT_REQUIRED"));
            }
            ContentType saveType = saveType();
            String id = idField.getText().strip();
            if (id.isEmpty()) {
                id = defaultId(name, parent);
            } else if (!id.equals(loadedId)) {
                id = CustomContent.normalize(id);
                if (!id.startsWith(saveType.prefix())) {
                    id = saveType.prefix() + id;
                }
            }
            if (loadedId != null && !id.equals(loadedId)) { // a copy: its features get their own IDs
                rebase(CustomContent.baseName(typeOf(loadedId), loadedId), CustomContent.baseName(saveType, id));
            }

            JsonObject data = loadedData.deepCopy();
            collect(data, id);
            JsonObject stored = dataToSave(data);
            if (stored == null) {
                CustomContent.deleteData(saveType, parent, id);
            }
            CustomContent.save(saveType, parent, id, stored, name, hasDescription() ? descriptionArea.getText() : null);
            for (Map.Entry<String, String> entry : newNames.entrySet()) {
                CustomContent.ensureName(entry.getKey(), entry.getValue());
            }
            saveExtraTexts(id);

            // The same element moved to another class / species, or changed type: remove the old one
            if (id.equals(loadedId) && (typeOf(loadedId) != saveType
                    || (loadedParent != null && !loadedParent.equals(parent)))) {
                CustomContent.deleteData(typeOf(loadedId), loadedParent, loadedId);
            }

            CustomContent.reloadAll();
            NameLookup.refresh();
            Set<String> dropped = new HashSet<>(loadedTraits);
            dropped.removeAll(CustomContent.traitIds(data));
            CustomContent.removeUnusedTraits(dropped);

            loadedId = id;
            loadedParent = parent;
            loadedData = data;
            loadedTraits = CustomContent.traitIds(data);
            newNames.clear();
            idField.setText(id);
            if (parent != null) {
                parentChoice.setValue(parent);
            }
            existing.setValue(id);
            status.setText(translate("SAVED_AS") + ": " + id);
        } catch (IllegalArgumentException e) {
            status.setText(e.getMessage());
        } catch (IOException | RuntimeException e) {
            status.setText(translate("FAILED_TO_SAVE") + ": " + e);
        }
    }

    private void clearAll() {
        loadedId = null;
        loadedParent = null;
        loadedData = new JsonObject();
        loadedTraits = new HashSet<>();
        newNames.clear();
        idField.clear();
        nameField.clear();
        descriptionArea.clear();
        clearFields();
    }

    /** Called when any custom content changed: the choices offered may have changed. */
    protected void refreshLists() {
        if (parentChoice != null) {
            String parent = parentChoice.getValue();
            parents.setAll(CustomContent.ids(type.parentType(), null));
            parentChoice.updateCombinedItems();
            parentChoice.setValue(parent);
        }
        refreshList();
    }

    private void refreshList() {
        String selected = existing.getValue();
        ids.setAll(type.hasParent() && parent() == null ? List.of() : listIds(parent()));
        existing.updateCombinedItems();
        existing.setValue(ids.contains(selected) ? selected : null);
    }

    protected void setStatus(String text) {
        status.setText(text);
    }

    protected static String translate(String key) {
        return TranslationManager.getTranslation(key);
    }

    /** The texts that need the language files: a shortcut for the editors. */
    protected static String text(String file, String key) {
        return CustomTexts.get(file, key);
    }
}
