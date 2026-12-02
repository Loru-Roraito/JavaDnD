package com.dnd.frontend.tooltip;

import java.util.function.Consumer;

import com.dnd.frontend.language.TranslationManager;
import com.dnd.utils.items.ItemEntry;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Bounds;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.stage.Popup;

/**
 * Text field with a suggestion popup. Accepts an optional quantity prefix ("3 Arrows"),
 * which is kept when a suggestion is picked.
 */
public class SuggestionTextField extends TextField {
    private static final int VISIBLE_ROWS = 5;
    private static final int ROW_HEIGHT = 24; // TODO: make dynamic

    private final Popup suggestionPopup = new Popup();
    private final ListView<String> suggestionList = new ListView<>();
    private final ObservableList<String> elementsList;

    public SuggestionTextField(String promptText, ObservableList<String> elementsList) {
        this.elementsList = elementsList;
        setPromptText(promptText);

        setOnMouseClicked(_ -> FrozenTooltipManager.isFrozen().set(true));

        suggestionPopup.getContent().add(suggestionList);
        suggestionPopup.setAutoHide(true);

        textProperty().addListener((_, _, newValue) -> updateSuggestions(newValue));

        suggestionList.setOnMouseClicked(_ -> acceptSuggestion());
        suggestionList.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case TAB, ENTER -> {
                    acceptSuggestion();
                    requestFocus();
                    suggestionList.getSelectionModel().clearSelection();
                }
                case ESCAPE -> {
                    suggestionPopup.hide();
                    requestFocus();
                }
                default -> { }
            }
        });

        // Hide popup when the field loses focus (unless the focus went to the suggestion list)
        focusedProperty().addListener((_, _, isNowFocused) -> {
            if (!isNowFocused && !suggestionList.isFocused()) {
                suggestionPopup.hide();
                FrozenTooltipManager.isFrozen().set(false);
            }
        });
    }

    /**
     * ENTER submits the typed entry, with the name translated back to its key
     * ("KEY" or "QUANTITY KEY"), then clears the field. ESCAPE clears it.
     */
    public void setOnSubmit(Consumer<String> onSubmit) {
        setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case ENTER -> {
                    ItemEntry entry = ItemEntry.parse(getText());
                    if (!entry.name().isEmpty()) {
                        onSubmit.accept(entry.withName(TranslationManager.getOriginal(entry.name())).toString());
                        clear();
                    }
                }
                case ESCAPE -> {
                    clear();
                    getParent().requestFocus();
                }
                default -> { }
            }
        });
    }

    private void updateSuggestions(String text) {
        if (text == null || text.isBlank()) {
            suggestionPopup.hide();
            return;
        }

        // Search on the name only, not the quantity prefix
        String searchText = ItemEntry.parse(text).name().toLowerCase();
        ObservableList<String> filteredItems = FXCollections.observableArrayList();
        for (String item : elementsList) {
            if (item.toLowerCase().contains(searchText)) {
                filteredItems.add(item);
            }
        }

        if (filteredItems.isEmpty()) {
            suggestionPopup.hide();
            return;
        }

        suggestionList.setItems(filteredItems);
        suggestionList.setPrefHeight(Math.min(filteredItems.size(), VISIBLE_ROWS) * ROW_HEIGHT + 2);
        suggestionList.getSelectionModel().selectFirst();

        if (!suggestionPopup.isShowing()) {
            Bounds bounds = localToScreen(getBoundsInLocal());
            if (bounds != null) {
                suggestionPopup.show(this, bounds.getMinX(), bounds.getMaxY());
            }
        }
    }

    private void acceptSuggestion() {
        String selectedItem = suggestionList.getSelectionModel().getSelectedItem();
        if (selectedItem == null) {
            return;
        }
        // Keep the quantity prefix if there is one
        setText(ItemEntry.parse(getText()).withName(selectedItem).toString());
        suggestionPopup.hide();
        requestFocus();
        positionCaret(getText().length());
    }
}
