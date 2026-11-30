package com.dnd.utils;

public class Numbers {
    private Numbers() {}

    public static int parseIntOr(String text, int fallback) {
        if (text == null || text.isBlank()) return fallback;
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}