package com.dnd.frontend.content;

import com.dnd.frontend.language.TranslationManager;
import com.dnd.frontend.tooltip.TooltipLabel;

import javafx.geometry.HPos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

/** A two-column form: labels on the left, fields on the right. */
class Form extends GridPane {
    private int row;

    Form() {
        getStyleClass().add("grid-pane");
        setHgap(8);
        setVgap(6);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(150);
        labels.setHalignment(HPos.RIGHT);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        fields.setFillWidth(true);
        getColumnConstraints().addAll(labels, fields);
    }

    /** A row with a label (a translation key, which also gives the label its tooltip) and a field. */
    <T extends Node> T row(String labelKey, T field) {
        TooltipLabel label = new TooltipLabel(TranslationManager.getTranslation(labelKey), labelKey);
        add(label, 0, row);
        add(field, 1, row);
        GridPane.setValignment(label, VPos.TOP);
        GridPane.setHgrow(field, Priority.ALWAYS);
        row++;
        return field;
    }

    /** A field over both columns. */
    <T extends Node> T wide(T node) {
        add(node, 0, row, 2, 1);
        GridPane.setHgrow(node, Priority.ALWAYS);
        GridPane.setHalignment(node, HPos.LEFT);
        row++;
        return node;
    }

    /** A title that starts a group of fields. */
    void section(String titleKey) {
        if (row > 0) {
            wide(new Separator());
        }
        Label title = new Label(TranslationManager.getTranslation(titleKey));
        title.getStyleClass().add("bold-label");
        wide(title);
    }

    /** Shows or hides rows by their nodes (both the label and the field). */
    void setRowVisible(Node field, boolean visible) {
        Integer fieldRow = GridPane.getRowIndex(field);
        for (Node node : getChildren()) {
            if (fieldRow != null && fieldRow.equals(GridPane.getRowIndex(node))) {
                node.setVisible(visible);
                node.setManaged(visible);
            }
        }
    }
}
