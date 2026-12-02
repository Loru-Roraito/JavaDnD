package com.dnd.frontend.portrait;

import java.util.Arrays;
import java.util.Locale;

import com.dnd.backend.PortraitCatalog;
import com.dnd.backend.PortraitCatalog.Layer;
import com.dnd.backend.PortraitCatalog.Tint;
import com.dnd.frontend.Layouts;
import com.dnd.frontend.ViewModel;
import com.dnd.frontend.language.TranslationManager;

import javafx.beans.property.StringProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/** Shows the character portrait with the controls to choose its colors and features. */
public class PortraitPane extends VBox {
    private final ViewModel character;
    private final ImageView imageView = new ImageView();
    private final Label noPortrait = new Label(getTranslation("NO_PORTRAIT"));
    private final GridPane features = new GridPane();
    private String shownPrefix = "";

    public PortraitPane(ViewModel character) {
        super(8);
        this.character = character;
        setAlignment(Pos.TOP_CENTER);

        double size = Layouts.baseFontSize() * 50;
        imageView.setFitWidth(size);
        imageView.setFitHeight(size);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);
        noPortrait.setWrapText(true);
        StackPane frame = new StackPane(imageView, noPortrait);
        frame.setMinSize(size, size);
        frame.setPrefSize(size, size);
        frame.setMaxSize(size, size);

        GridPane colors = new GridPane();
        colors.getStyleClass().add("grid-pane");
        int row = 0;
        for (Tint tint : Tint.values()) {
            colors.add(new Label(getTranslation(tint.name() + "_COLOR")), 0, row);
            colors.add(colorPicker(tint), 1, row);
            row++;
        }

        features.getStyleClass().add("grid-pane");

        Button randomize = new Button(getTranslation("PORTRAIT_RANDOMIZE"));
        randomize.setOnAction(_ -> character.randomizePortrait());

        getChildren().addAll(frame, colors, features, randomize);

        // Redraw whenever something the portrait depends on changes
        character.getSpecies().addListener(_ -> refresh());
        character.getGender().addListener(_ -> refresh());
        for (Tint tint : Tint.values()) {
            character.getPortraitValue(tint.key()).addListener(_ -> redraw());
        }
        for (Layer layer : Layer.values()) {
            character.getPortraitValue(layer.name()).addListener(_ -> redraw());
        }
        refresh();
    }

    private ColorPicker colorPicker(Tint tint) {
        StringProperty value = character.getPortraitValue(tint.key());
        ColorPicker picker = new ColorPicker(toColor(value.get(), tint));
        picker.getCustomColors().addAll(
            Arrays.stream(PortraitCatalog.palette(tint, character.getSpecies().get())).map(Color::web).toList());
        picker.valueProperty().addListener((_, _, newColor) -> {
            String hex = toHex(newColor);
            if (!hex.equalsIgnoreCase(value.get())) {
                value.set(hex);
            }
        });
        value.addListener((_, _, newValue) -> {
            Color color = toColor(newValue, tint);
            if (!color.equals(picker.getValue())) {
                picker.setValue(color);
            }
        });
        return picker;
    }

    /** Called when species or gender change: the available features may be different. */
    private void refresh() {
        String prefix = currentPrefix();
        if (!String.valueOf(prefix).equals(shownPrefix)) {
            shownPrefix = String.valueOf(prefix);
            buildFeatureControls(prefix);
        }
        redraw();
    }

    private void buildFeatureControls(String prefix) {
        features.getChildren().clear();
        int row = 0;
        for (Layer layer : Layer.values()) {
            int count = PortraitCatalog.variants(prefix, layer);
            if (count < 2) {
                continue; // nothing to choose
            }
            StringProperty value = character.getPortraitValue(layer.name());
            Label shown = new Label();
            Runnable updateShown = () -> shown.setText(variantOf(value.get(), count) + " / " + count);
            value.addListener(_ -> updateShown.run());
            updateShown.run();

            Button previous = new Button("<");
            previous.setOnAction(_ -> value.set(String.valueOf(Math.floorMod(variantOf(value.get(), count) - 2, count) + 1)));
            Button next = new Button(">");
            next.setOnAction(_ -> value.set(String.valueOf(variantOf(value.get(), count) % count + 1)));

            HBox selector = new HBox(4, previous, shown, next);
            selector.setAlignment(Pos.CENTER_LEFT);
            features.add(new Label(getTranslation("PORTRAIT_" + layer.name())), 0, row);
            features.add(selector, 1, row);
            row++;
        }
    }

    private void redraw() {
        String species = character.getSpecies().get();
        Image image = PortraitRenderer.render(currentPrefix(), key -> character.getPortraitValue(key).get(), species);
        imageView.setImage(image);
        noPortrait.setVisible(image == null);
    }

    private String currentPrefix() {
        return PortraitCatalog.prefix(character.getSpecies().get(), character.getGender().get());
    }

    private Color toColor(String hex, Tint tint) {
        if (hex == null || hex.isEmpty()) {
            hex = PortraitCatalog.defaultColor(tint, character.getSpecies().get());
        }
        try {
            return Color.web(hex);
        } catch (IllegalArgumentException e) {
            return Color.WHITE;
        }
    }

    private static String toHex(Color color) {
        return String.format(Locale.ROOT, "#%02x%02x%02x",
            Math.round(color.getRed() * 255), Math.round(color.getGreen() * 255), Math.round(color.getBlue() * 255));
    }

    private static int variantOf(String text, int count) {
        int variant;
        try {
            variant = Integer.parseInt(text);
        } catch (NumberFormatException | NullPointerException e) {
            variant = 1;
        }
        return Math.floorMod(variant - 1, count) + 1;
    }

    private static String getTranslation(String key) {
        return TranslationManager.getTranslation(key);
    }
}
