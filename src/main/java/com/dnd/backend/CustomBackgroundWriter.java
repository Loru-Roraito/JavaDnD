package com.dnd.backend;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.dnd.frontend.language.TranslationManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

public class CustomBackgroundWriter {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static String upsertBackground(
        String itemName,
        String description,
        String tool,
        String feat,
        String[] abilities,
        String[] skills,
        String[] equipmentA,
        int equipmentB
    ) throws IOException {
        BackgroundBuilder builder = new BackgroundBuilder(itemName)
            .setDescription(description)
            .setTool(tool)
            .setFeat(feat)
            .setAbilities(abilities)
            .setSkills(skills)
            .setEquipmentA(equipmentA)
            .setEquipmentB(equipmentB);
        return upsertBackgroundFromBuilder(builder);
    }

    private static String upsertBackgroundFromBuilder(BackgroundBuilder builder) throws IOException {
        String key = toBackgroundKey(builder.getName());
        String cleanName = builder.getName().trim();
        String cleanDescription = builder.getDescription() == null ? "" : builder.getDescription().trim();

        Path customDir = CustomContentFiles.customDirectory();

        upsertBackgroundJsonFromBuilder(customDir.resolve("groups.json"), key, builder);
        for (String language : GroupManager.getInstance().getStrings("languages")) {
            String lan = GroupManager.getInstance().getString("languages", language);
            CustomContentFiles.upsertProperty(customDir.resolve("translations_" + lan + ".properties"), key, cleanName);
            CustomContentFiles.upsertProperty(customDir.resolve(glossaryFile(lan)), key + DESCRIPTION_SUFFIX, cleanDescription);
            CustomContentFiles.removeProperty(customDir.resolve(legacyDefinitionsFile(lan)), key);
        }

        return key;
    }

    /** The description is the background's glossary definition (opened with F on the background). */
    private static final String DESCRIPTION_SUFFIX = ".text";

    private static String glossaryFile(String language) {
        return "glossary_" + language + ".properties";
    }

    /** Where descriptions were saved before the glossary existed. */
    private static String legacyDefinitionsFile(String language) {
        return "definitions_" + language + ".properties";
    }

    private static String toBackgroundKey(String itemName) {
        String normalized = itemName.trim().toUpperCase()
            .replace("'", "")
            .replace("\u2019", "")
            .replaceAll("[^A-Z0-9]+", "_")
            .replaceAll("_+", "_")
            .replaceAll("^_", "")
            .replaceAll("_$", "");
        return "BACKGROUND_" + normalized;
    }

    private static void upsertBackgroundJsonFromBuilder(
        Path jsonPath,
        String key,
        BackgroundBuilder builder
    ) throws IOException {
        JsonObject root = CustomContentFiles.readJson(jsonPath);

        JsonObject backgrounds = root.has("backgrounds") && root.get("backgrounds").isJsonObject()
            ? root.getAsJsonObject("backgrounds")
            : new JsonObject();

        JsonObject background = new JsonObject();
        background.addProperty("tool", builder.getTool());
        background.addProperty("feat", builder.getFeat());
        background.add("abilities", GSON.toJsonTree(builder.getAbilities()));
        background.add("skills", GSON.toJsonTree(builder.getSkills()));
        background.add("equipment", GSON.toJsonTree(builder.getEquipmentA()));
        background.addProperty("gold", builder.getEquipmentB());

        backgrounds.add(key, background);
        root.add("backgrounds", backgrounds);

        CustomContentFiles.writeJson(jsonPath, root);
    }

    public static List<String> getCustomBackgroundKeys() throws IOException {
        Path customDir = CustomContentFiles.customDirectory();
        Path jsonPath = customDir.resolve("groups.json");
        if (!Files.exists(jsonPath)) {
            return new ArrayList<>();
        }

        JsonObject root = CustomContentFiles.readJson(jsonPath);

        JsonObject backgrounds = root.has("backgrounds") && root.get("backgrounds").isJsonObject()
            ? root.getAsJsonObject("backgrounds")
            : null;
        if (backgrounds == null) {
            return new ArrayList<>();
        }

        List<String> keys = new ArrayList<>();
        for (String key : backgrounds.keySet()) {
            keys.add(key);
        }
        Collections.sort(keys);
        return keys;
    }

    public static CustomBackgroundData getCustomBackground(String key) throws IOException {
        if (key == null || key.isEmpty()) {
            throw new IllegalArgumentException("Background key is required.");
        }

        String cleanKey = key.trim();
        Path customDir = CustomContentFiles.customDirectory();
        Path jsonPath = customDir.resolve("groups.json");
        if (!Files.exists(jsonPath)) {
            return null;
        }

        JsonObject root = CustomContentFiles.readJson(jsonPath);

        JsonObject backgrounds = root.has("backgrounds") && root.get("backgrounds").isJsonObject()
            ? root.getAsJsonObject("backgrounds")
            : null;
        if (backgrounds == null || !backgrounds.has(cleanKey)) {
            return null;
        }

        JsonObject background = root.getAsJsonObject("backgrounds").getAsJsonObject(cleanKey);
        String tool = background.has("tool") ? background.get("tool").getAsString() : "";
        String feat = background.has("feat") ? background.get("feat").getAsString() : "";
        String[] abilities = background.has("abilities") ? jsonArrayToStrings(background.getAsJsonArray("abilities")) : new String[0];
        String[] skills = background.has("skills") ? jsonArrayToStrings(background.getAsJsonArray("skills")) : new String[0];
        String[] equipmentA = background.has("equipment") ? jsonArrayToStrings(background.getAsJsonArray("equipment")) : new String[0];
        int equipmentB = background.has("gold") ? background.get("gold").getAsInt() : 0;

        String lan = TranslationManager.getLang();
        String name = CustomContentFiles.getProperty(customDir.resolve("translations_" + lan + ".properties"), cleanKey, cleanKey);
        String description = CustomContentFiles.getProperty(customDir.resolve(glossaryFile(lan)), cleanKey + DESCRIPTION_SUFFIX, "");
        if (description.isEmpty()) { // saved by an older version
            description = CustomContentFiles.getProperty(customDir.resolve(legacyDefinitionsFile(lan)), cleanKey, "");
        }

        return new CustomBackgroundData(
            cleanKey,
            name,
            description,
            tool,
            feat,
            abilities,
            skills,
            equipmentA,
            equipmentB
        );
    }

    public static final class CustomBackgroundData {
        private final String key;
        private final String name;
        private final String description;
        private final String tool;
        private final String feat;
        private final String[] abilities;
        private final String[] skills;
        private final String[] equipmentA;
        private final int equipmentB;
        
        public CustomBackgroundData(
            String key,
            String name,
            String description,
            String tool,
            String feat,
            String[] abilities,
            String[] skills,
            String[] equipmentA,
            int equipmentB
        ) {
            this.key = key;
            this.name = name;
            this.description = description;
            this.tool = tool;
            this.feat = feat;
            this.abilities = abilities;
            this.skills = skills;
            this.equipmentA = equipmentA;
            this.equipmentB = equipmentB;
        }

        public String getKey() {
            return key;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public String getTool() {
            return tool;
        }

        public String getFeat() {
            return feat;
        }

        public String[] getAbilities() {
            return abilities;
        }

        public String[] getSkills() {
            return skills;
        }

        public String[] getEquipmentA() {
            return equipmentA;
        }

        public int getEquipmentB() {
            return equipmentB;
        }
    }

    public static final class BackgroundBuilder {
        private String name;
        private String description;
        private String tool;
        private String feat;
        private String[] abilities = new String[0];
        private String[] skills = new String[0];
        private String[] equipmentA = new String[0];
        private int equipmentB;

        public BackgroundBuilder(String name) {
            if (name == null || name.trim().isEmpty()) {
                throw new IllegalArgumentException("Background name is required.");
            }
            this.name = name;
        }

        public BackgroundBuilder setDescription(String description) {
            this.description = description;
            return this;
        }

        public BackgroundBuilder setTool(String tool) {
            this.tool = tool;
            return this;
        }

        public BackgroundBuilder setFeat(String feat) {
            this.feat = feat;
            return this;
        }

        public BackgroundBuilder setAbilities(String[] abilities) {
            this.abilities = abilities != null ? abilities : new String[0];
            return this;
        }

        public BackgroundBuilder setSkills(String[] skills) {
            this.skills = skills != null ? skills : new String[0];
            return this;
        }

        public BackgroundBuilder setEquipmentA(String[] equipmentA) {
            this.equipmentA = equipmentA != null ? equipmentA : new String[0];
            return this;
        }

        public BackgroundBuilder setEquipmentB(int equipmentB) {
            this.equipmentB = equipmentB;
            return this;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public String getTool() {
            return tool;
        }

        public String getFeat() {
            return feat;
        }

        public String[] getAbilities() {
            return abilities;
        }

        public String[] getSkills() {
            return skills;
        }

        public String[] getEquipmentA() {
            return equipmentA;
        }

        public int getEquipmentB() {
            return equipmentB;
        }
    }

    private static String[] jsonArrayToStrings(com.google.gson.JsonArray array) {
        if (array == null) {
            return new String[0];
        }

        List<String> values = new ArrayList<>();
        array.forEach(element -> values.add(element.getAsString()));
        return values.toArray(String[]::new);
    }

    public static void deleteBackground(String key) throws IOException {
        if (key == null || key.isEmpty()) {
            throw new IllegalArgumentException("Background key is required.");
        }

        String cleanKey = key.trim();

        Path customDir = CustomContentFiles.customDirectory();
        removeBackgroundFromJson(customDir.resolve("groups.json"), cleanKey);
        for (String language : GroupManager.getInstance().getStrings("languages")) {
            String lan = GroupManager.getInstance().getString("languages", language);
            CustomContentFiles.removeProperty(customDir.resolve("translations_" + lan + ".properties"), cleanKey);
            CustomContentFiles.removeProperty(customDir.resolve(glossaryFile(lan)), cleanKey + DESCRIPTION_SUFFIX);
            CustomContentFiles.removeProperty(customDir.resolve(legacyDefinitionsFile(lan)), cleanKey);
        }
    }

    private static void removeBackgroundFromJson(Path jsonPath, String key) throws IOException {
        if (!Files.exists(jsonPath)) {
            return;
        }

        JsonObject root = CustomContentFiles.readJson(jsonPath);

        JsonObject backgrounds = root.has("backgrounds") && root.get("backgrounds").isJsonObject()
            ? root.getAsJsonObject("backgrounds")
            : null;

        if (backgrounds == null || !backgrounds.has(key)) {
            return;
        }

        backgrounds.remove(key);
        root.add("backgrounds", backgrounds);
        CustomContentFiles.writeJson(jsonPath, root);
    }

}
