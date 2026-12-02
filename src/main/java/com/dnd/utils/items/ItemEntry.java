package com.dnd.utils.items;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An item reference as written in data files and text fields: either "NAME" or "QUANTITY NAME".
 */
public record ItemEntry(int quantity, String name) {
    private static final Pattern WITH_QUANTITY = Pattern.compile("(\\d{1,6})\\s+(.+)");

    public static ItemEntry parse(String text) {
        String trimmed = text == null ? "" : text.trim();
        Matcher matcher = WITH_QUANTITY.matcher(trimmed);
        if (matcher.matches()) {
            return new ItemEntry(Integer.parseInt(matcher.group(1)), matcher.group(2).trim());
        }
        return new ItemEntry(1, trimmed);
    }

    public ItemEntry withName(String newName) {
        return new ItemEntry(quantity, newName);
    }

    @Override
    public String toString() {
        return quantity == 1 ? name : quantity + " " + name;
    }
}
