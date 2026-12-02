package com.dnd.frontend.language;

import java.util.Properties;

public class DescriptionManager {
    private static final Properties itemDescriptions = new Properties();
    private static final Properties traitDescriptions = new Properties();
    private static final Properties spellDescriptions = new Properties();
    private static final Properties ingredients = new Properties();

    public static void initialize(String language) {
        PropertiesLoader.replace(itemDescriptions, PropertiesLoader.load("itemDescriptions", language, true));
        PropertiesLoader.replace(traitDescriptions, PropertiesLoader.load("traitDescriptions", language, true));
        PropertiesLoader.replace(spellDescriptions, PropertiesLoader.load("spellDescriptions", language, false));
        PropertiesLoader.replace(ingredients, PropertiesLoader.load("spellMaterials", language, false));
    }

    public static String getItemDescription(String key) {
        return itemDescriptions.getProperty(key, "");
    }

    public static String getTraitDescription(String key) {
        return traitDescriptions.getProperty(key, "");
    }

    public static String getSpellDescription(String key) {
        return spellDescriptions.getProperty(key, "");
    }

    public static String getSpellIngredient(String key) {
        return ingredients.getProperty(key, "");
    }
}
