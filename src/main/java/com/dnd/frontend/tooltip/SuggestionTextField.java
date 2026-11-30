package com.dnd.frontend.tooltip;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Bounds;
import javafx.scene.control.TextField;
import javafx.scene.control.ListView;
import javafx.stage.Popup;

public class SuggestionTextField extends TextField {
    public SuggestionTextField(String promptText, ObservableList<String> elementsList) {
        super();
        this.setPromptText(promptText);

        this.setOnMouseClicked(event -> {
            FrozenTooltipManager.isFrozen().set(true);
        });

        Popup suggestionPopup = new Popup();
        ListView<String> suggestionList = new ListView<>();
        suggestionPopup.getContent().add(suggestionList);
        suggestionPopup.setAutoHide(true);

        this.textProperty().addListener((_, _, newValue) -> {
            if (newValue == null || newValue.trim().isEmpty()) {
                suggestionPopup.hide();
                return;
            }

            // Extract the item name (remove quantity prefix if present)
            String searchText = newValue.trim();
            if (searchText.split(" ")[0].matches("\\d+") && searchText.split(" ").length > 1) {
                searchText = searchText.substring(searchText.indexOf(" ") + 1);
            }

            // Filter items based on input
            ObservableList<String> filteredItems = FXCollections.observableArrayList();
            for (String item : elementsList) {
                if (item.toLowerCase().contains(searchText.toLowerCase())) {
                    filteredItems.add(item);
                }
            }

            if (filteredItems.isEmpty()) {
                suggestionPopup.hide();
            } else {
                suggestionList.setItems(filteredItems);
        
                // Adjust height based on number of items (max 5 visible)
                int visibleItems = Math.min(filteredItems.size(), 5);
                suggestionList.setPrefHeight(visibleItems * 24 + 2); // TODO: make dynamic
                suggestionList.getSelectionModel().selectFirst();
                
                // Show popup below the text field
                if (!suggestionPopup.isShowing()) {
                    Bounds bounds = this.localToScreen(this.getBoundsInLocal());
                    if (bounds != null) {
                        suggestionPopup.show(this, bounds.getMinX(), bounds.getMaxY());
                    }
                }
            }
        });

        
        // Handle selection from suggestion list
        Runnable suggestionHandler = () -> {
            String selectedItem = suggestionList.getSelectionModel().getSelectedItem();
            if (selectedItem != null) {
                // Preserve quantity prefix if it exists
                String currentText = this.getText().trim();
                if (currentText.split(" ")[0].matches("\\d+")) {
                    String quantity = currentText.split(" ")[0];
                    this.setText(quantity + " " + selectedItem);
                } else {
                    this.setText(selectedItem);
                }
                suggestionPopup.hide();
                this.requestFocus();
                this.positionCaret(this.getText().length());
            }
        };

        suggestionList.setOnMouseClicked(_ -> {
            suggestionHandler.run();
        });

        suggestionList.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case TAB -> {
                    suggestionHandler.run();
                    this.requestFocus();
                    suggestionList.getSelectionModel().clearSelection();
                }
                case ESCAPE -> {
                    suggestionPopup.hide();
                    this.requestFocus();
                }
                case ENTER -> {
                    suggestionHandler.run();
                    this.requestFocus();
                    suggestionList.getSelectionModel().clearSelection();
                }
                default -> {
                }
            }
        });

        // Hide popup when text field loses focus (unless clicking on suggestion list)
        this.focusedProperty().addListener((_, _, isNowFocused) -> {
            if (!isNowFocused && !suggestionList.isFocused()) {
                suggestionPopup.hide();
                FrozenTooltipManager.isFrozen().set(false);
            }
        });
    }
}
