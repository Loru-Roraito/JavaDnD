package com.dnd.frontend;

import com.dnd.utils.Numbers;
import com.dnd.utils.observables.ObservableInteger;

import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

/** Helpers for text fields that hold whole, non-negative numbers. */
public final class NumericFields {
    /** Enough for any value in the app, small enough that Integer.parseInt can't overflow. */
    public static final int DEFAULT_MAX_DIGITS = 6;

    private NumericFields() {}

    /** Accepts only digits, at most maxDigits of them (empty is allowed, so the field can be cleared). */
    public static TextFormatter<String> digits(int maxDigits) {
        String pattern = "\\d{0," + maxDigits + "}";
        return new TextFormatter<>(change -> change.getControlNewText().matches(pattern) ? change : null);
    }

    public static TextFormatter<String> digits() {
        return digits(DEFAULT_MAX_DIGITS);
    }

    /**
     * Two-way binding between a numeric field and an integer. An empty field counts as 0,
     * but isn't overwritten with "0" while the user is clearing it to type a new number.
     */
    public static void bind(TextField field, ObservableInteger value, int maxDigits) {
        field.setTextFormatter(digits(maxDigits));
        field.setText(String.valueOf(value.get()));
        field.textProperty().addListener((_, _, text) -> value.set(Numbers.parseIntOr(text, 0)));
        value.addListener(newValue -> {
            if (Numbers.parseIntOr(field.getText(), 0) != newValue) {
                field.setText(String.valueOf(newValue));
            }
        });
    }
}
