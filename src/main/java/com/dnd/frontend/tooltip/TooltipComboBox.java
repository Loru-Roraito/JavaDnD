package com.dnd.frontend.tooltip;

import java.text.Collator;
import java.util.Locale;
import java.util.regex.Pattern;

import com.dnd.frontend.language.DefinitionManager;
import com.dnd.frontend.language.TranslationManager;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Bounds;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PopupControl;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.StringConverter;

public class TooltipComboBox extends ComboBox<String> {
    private final TabPane mainTabPane;
    private String hoveredItem;
    private ListView<String> listView;
    private PopupControl popup;
    private TooltipLabel replacementLabel; // Label to show when disabled
    private final ObservableList<String> combinedItems; // Combined list with current selection
    private final ObservableList<String> sourceItems; // Reference to original items
    private final ObservableList<String> forbiddenItems;
    private final Tooltip tooltip;

    public TooltipComboBox(ObservableList<String> items, TabPane mainTabPane) {
        this(items, mainTabPane, FXCollections.observableArrayList(), true);
    }

    public TooltipComboBox(ObservableList<String> items, TabPane mainTabPane, boolean sort) {
        this(items, mainTabPane, FXCollections.observableArrayList(), sort);
    }

    public TooltipComboBox(ObservableList<String> items, TabPane mainTabPane, ObservableList<String> forbiddenItems) {
        this(items, mainTabPane, forbiddenItems, true);
    }

    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?");
    private static int randomFirst(String a, String b) {
        boolean ra = a.equals("RANDOM");
        boolean rb = b.equals("RANDOM");
        if (ra == rb) return 0;
        return ra ? -1 : 1;
    }

    public TooltipComboBox(ObservableList<String> items, TabPane mainTabPane, ObservableList<String> forbiddenItems, boolean sort) {
        super(FXCollections.observableArrayList());
        this.mainTabPane = mainTabPane;
        sourceItems = items;
        this.forbiddenItems = forbiddenItems;
        combinedItems = FXCollections.observableArrayList(items);

        // Create a sorted view of the items
        SortedList<String> sortedItems = new SortedList<>(combinedItems);
        setItems(sortedItems);
        if (sort) {
            Collator collator = Collator.getInstance(Locale.forLanguageTag(TranslationManager.getLang()));
            sortedItems.setComparator((s1, s2) -> {
                int random = randomFirst(s1, s2);
                if (random != 0 || s1.equals("RANDOM")) return random;

                boolean n1 = NUMBER.matcher(s1).matches();
                boolean n2 = NUMBER.matcher(s2).matches();
                if (n1 && n2) return Double.compare(Double.parseDouble(s1), Double.parseDouble(s2));
                if (n1 != n2) return n1 ? -1 : 1; // numbers before text

                return collator.compare(getTranslation(s1), getTranslation(s2));
            });
        } else {
            sortedItems.setComparator(TooltipComboBox::randomFirst);
        }
    
        this.setConverter(new StringConverter<>() {
            @Override
            public String toString(String key) {
                if (key == null || key.isBlank()) {
                    return "";
                } else {
                    return getTranslation(key);
                }
            }

            @Override
            public String fromString(String string) {
                return getValue();
            }
        });

        this.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setText(getPromptText());
                } else {
                    setText(getTranslation(item));
                }
            }
        });

        tooltip = assignTooltip();
        createPopup();
        setupKeyListener();
        setupComboBoxScrolling();
        setupClickHandling();
        setupDisabledListener();
        updateLabel();
    }
    
    public void updateCombinedItems() {
        String currentValue = getValue();
        ObservableList<String> newItems = FXCollections.observableArrayList(sourceItems);

        newItems.removeAll(forbiddenItems);
        
        // Add current selection if not already in the list
        if (currentValue != null && !currentValue.equals("") && !newItems.contains(currentValue)) {
            newItems.add(currentValue);
        }
        
        // Temporarily clear value before updating the list so that the
        // selection model doesn't shift to a wrong index during setAll.
        // Then restore it afterward to force the display cell to refresh.
        combinedItems.setAll(newItems);
    }

    public TooltipLabel getLabel() {
        return replacementLabel;
    }

    private void setupDisabledListener() {
        replacementLabel = new TooltipLabel("", "", mainTabPane);
        replacementLabel.getStyleClass().add("combo-box-disabled-label");
        replacementLabel.setVisible(false);
        replacementLabel.setManaged(false);

        // Listen for disabled state changes
        this.disabledProperty().addListener((_, _, isDisabled) -> {
            if (isDisabled) {
                updateLabel();
                if (!replacementLabel.getText().equals("   " + getTranslation("RANDOM"))) { // TODO: a bit convoluted
                    replacementLabel.setVisible(true);
                    replacementLabel.setManaged(true);
                } else {
                    replacementLabel.setVisible(false);
                    replacementLabel.setManaged(false);
                }
                this.setVisible(false);
                this.setManaged(false);
            } else {
                replacementLabel.setVisible(false);
                replacementLabel.setManaged(false);
                this.setVisible(true);
                this.setManaged(true);
            }
        });

        this.valueProperty().addListener((_, _, _) -> {
            updateLabel();
            if (getValue() != null) {
                DefinitionManager.updateTooltip(this, tooltip, getTranslation(getValue()));
            } else {
                DefinitionManager.updateTooltip(this, tooltip, "");
            }
        });
    }

    private void updateLabel() {
        if (getValue() == null || getValue().isBlank()) {
            replacementLabel.setText("");
            replacementLabel.update("");
            return;
        }
        String currentValue = getTranslation(getValue());
        if (currentValue != null) {
            // TODO: spaces
            replacementLabel.setText("   " + currentValue);
            replacementLabel.update(currentValue);
        } else {
            replacementLabel.setText("");
            replacementLabel.update("");
        }
    }

    private void createPopup() {
        // Create the ListView that will be in the popup
        listView = new ListView<>(getItems());
        updateListViewSize();
        
        // Apply ComboBox popup CSS classes
        listView.getStyleClass().add("list-view");
        // Create custom cells with tooltips
        listView.setCellFactory(_ -> new ListCell<String>() {
            {
                // Apply ComboBox list-cell styling
                this.getStyleClass().add("list-cell");
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setText(null);
                } else {
                    setText(getTranslation(item));
                }
            }

            {   // Event to track the hovered item
                this.setOnMouseEntered(_ -> {
                    hoveredItem = getItem();
                    DefinitionManager.updateTooltip(this, tooltip, getTranslation(hoveredItem));
                });
                
                // Handle mouse clicks on cells
                this.setOnMouseClicked(event -> {
                    if (!isEmpty() && getItem() != null) {
                        setValue(getItem()); // Set the value (even if it's the same)
                        hide(); // Always close the popup
                        event.consume(); // Prevent event from bubbling up
                    }
                });
            }
        });

        // Create the popup
        popup = new PopupControl() {
            {
                // Create a container that will hold the ListView
                StackPane container = new StackPane();
                container.getStyleClass().add("combo-box-popup");
                container.getChildren().add(listView);
                
                // Set the container as the scene root
                getScene().setRoot(container);
                setAutoFix(true);
                setAutoHide(true);
                setHideOnEscape(true);
            }
        };
    }

    private double calculateMaxItemWidth() {
        double maxWidth = this.getWidth(); // at minimum, match the ComboBox width
        javafx.scene.text.Font font = javafx.scene.text.Font.getDefault();
        for (String item : getItems()) {
            javafx.scene.text.Text text = new javafx.scene.text.Text(getTranslation(item));
            text.setFont(font);
            double textWidth = text.getLayoutBounds().getWidth() + 30; // padding + scrollbar
            if (textWidth > maxWidth) {
                maxWidth = textWidth;
            }
        }
        return maxWidth;
    }

    private void updateListViewSize() {
        listView.setMinHeight(Region.USE_PREF_SIZE);
        listView.setMaxHeight(Region.USE_PREF_SIZE);
        listView.setFixedCellSize(24); // TODO: dynamic
        listView.prefHeightProperty().bind(
            Bindings.min(Bindings.size(listView.getItems()), 10)
                .multiply(listView.getFixedCellSize())
                .add(5)
        );
        double width = calculateMaxItemWidth();
        listView.setPrefWidth(width);
        listView.setMinWidth(width);
        listView.setMaxWidth(width);
        listView.refresh(); // Force refresh after size change
    }

    @Override
    public void show() {
        updateCombinedItems();
        updateListViewSize(); // Ensure size is updated before showing
        if (!popup.isShowing()) {
            Platform.runLater(() -> {
                if (!popup.isShowing()) { // Double-check in the runLater                    
                    // Get the bounds of this ComboBox
                    Bounds bounds = this.localToScreen(this.getBoundsInLocal());
                    popup.show(this, bounds.getMinX(), bounds.getMaxY());
                    scrollToSelectedItem();
                }
            });
        }
    }

    @Override
    public void hide() {
        popup.hide();
    }
    
    private void setupClickHandling() {
        this.setOnMouseClicked(event -> {
            if (popup.isShowing()) {
                hide();
            } else {
                show();
            }
            event.consume(); // Prevent event from bubbling up
        });
    }

    private void scrollToSelectedItem() {
        Platform.runLater(() -> {
            try {
                if (getValue() != null && listView.getItems() != null && !listView.getItems().isEmpty()) {
                    int selectedIndex = listView.getItems().indexOf(getValue());
                    if (selectedIndex >= 0 && selectedIndex < listView.getItems().size()) {
                        if (selectedIndex >= 5) {
                            listView.scrollTo(Math.max(0, selectedIndex - 3));
                        }
                        listView.getSelectionModel().select(selectedIndex);
                    }
                }
            } catch (Exception e) {
                System.err.println("Error scrolling to selected item: " + e.getMessage());
            }
        });
    }

    private void setupComboBoxScrolling() {
        this.setOnShowing(_ -> scrollToSelectedItem());
    }

    // Direct access to ListView - no casting needed!
    public ListView<String> getListView() {
        return listView;
    }

    private Tooltip assignTooltip() {
        return DefinitionManager.assignTooltip(this, "");
    }

    private void setupKeyListener() {
        // Request focus when the mouse enters
        this.setOnMouseEntered(_ -> {
            if (!FrozenTooltipManager.isFrozen().get()) {
                this.requestFocus();
            }
        });
        
        this.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.T) {
                FrozenTooltipManager.freeze(tooltip, this, mainTabPane);
            } else if (event.getCode() == KeyCode.F) {
                openDefinitionTab(getTranslation(hoveredItem));
            }
        });

        this.setFocusTraversable(true);
    }

    private void openDefinitionTab(String text) {
        DefinitionManager.openDefinitionTab(text, mainTabPane);
    }

    private String getTranslation(String key) {
        return TranslationManager.getTranslation(key);
    }
}