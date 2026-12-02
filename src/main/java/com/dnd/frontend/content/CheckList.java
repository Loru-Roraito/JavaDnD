package com.dnd.frontend.content;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tooltip.TooltipContent;
import com.dnd.frontend.tooltip.Tooltips;

import javafx.scene.control.CheckBox;
import javafx.scene.layout.FlowPane;

/** A set of check boxes, one per ID, showing the IDs' translations. */
class CheckList extends FlowPane {
    private final Map<String, CheckBox> boxes = new LinkedHashMap<>();
    private Runnable onChange = () -> {};

    CheckList(Collection<String> ids) {
        super(12, 4);
        setItems(ids);
    }

    /** Replaces the choices, keeping what was selected. */
    void setItems(Collection<String> ids) {
        List<String> selected = selected();
        boxes.clear();
        getChildren().clear();
        for (String id : ids) {
            CheckBox box = new CheckBox(TranslationManager.getTranslation(id));
            Tooltips.install(box, () -> TooltipContent.of(id));
            box.selectedProperty().addListener((_, _, _) -> onChange.run());
            boxes.put(id, box);
            getChildren().add(box);
        }
        select(selected);
    }

    List<String> selected() {
        List<String> selected = new ArrayList<>();
        boxes.forEach((id, box) -> {
            if (box.isSelected()) {
                selected.add(id);
            }
        });
        return selected;
    }

    boolean isSelected(String id) {
        CheckBox box = boxes.get(id);
        return box != null && box.isSelected();
    }

    /** Selects exactly these IDs. IDs that aren't choices are added, so nothing loaded is lost. */
    void select(Collection<String> ids) {
        for (String id : ids) {
            if (!boxes.containsKey(id) && id != null && !id.isBlank()) {
                List<String> all = new ArrayList<>(boxes.keySet());
                all.add(id);
                setItems(all);
            }
        }
        boxes.forEach((id, box) -> box.setSelected(ids.contains(id)));
    }

    void setOnChange(Runnable onChange) {
        this.onChange = onChange;
    }
}
