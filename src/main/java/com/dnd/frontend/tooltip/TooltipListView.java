package com.dnd.frontend.tooltip;

import com.dnd.frontend.language.TranslationManager;

import javafx.collections.ObservableList;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;

/** A ListView of IDs: shows their translations, each row with its glossary tooltip. */
public class TooltipListView extends ListView<String> {

    public TooltipListView(ObservableList<String> items) {
        super(items);
        setCellFactory(_ -> new ListCell<>() {
            {
                Tooltips.install(this, () -> TooltipContent.of(getItem())); // cells are reused: read the item on hover
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null || item.isBlank() ? null : TranslationManager.getTranslation(item));
            }
        });
    }
}
