package com.dnd.backend;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.dnd.frontend.language.TranslationManager;
import com.dnd.utils.items.Item;
import com.dnd.utils.items.Proficiency;
import com.dnd.utils.items.Spell;
import com.dnd.utils.items.Trait;
import com.dnd.utils.observables.CustomObservableList;
import com.dnd.utils.observables.ObservableItem;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import javafx.stage.FileChooser;
import javafx.stage.Stage;

// TODO: give a look at the class as a whole. I have done the important parts, but I filled the rest with AI, so I need to check
public class CharacterSerializer {
    /** Bump when the format changes, and handle older versions in fromData(). */
    public static final int CURRENT_VERSION = 2; // 2: item quantities, customized health
    private static final String EXTENSION = ".dnd";

    private static final Gson gson = new GsonBuilder()
        .setPrettyPrinting()
        .create();

    public static class CharacterData {
        public int version; // 0 for files written before the field existed
        public String name;
        public String gender;
        public String species;
        public String lineage;
        public String[] classes;
        public String[] weaponMasteries;
        public String[] subclasses;
        public String background;
        public String[] levelsShown;
        public String alignment;
        public String size;
        public String languageOne;
        public String languageTwo;
        public String generationMethod;
        public String healthMethod;
        public String finesseAbility;
        public String userDescription;
        public Map<String, String> portrait; // null in files written before portraits existed
        public int health;
        public int customizedHealth;
        public int temporaryHP;
        public int currentHealth;
        public int customHealth;
        public int customAC;
        public int exhaustion;

        public int[] abilityBases;
        public boolean[] abilityPlusOnes;
        public boolean[] abilityPlusTwos;
        public boolean[] skillProficiencies;
        public boolean[] customSkills;
        public boolean[] customExpertises;
        public boolean[] skillExpertises;

        public String[][] feats;
        public String[][] fightingStyles;
        public String[][] featOnes;
        public String[][] featTwos;

        public String[] classEquipment;
        public String[] backgroundEquipment;

        public int[] moneys;
        public int[] availableSpellSlots;

        public boolean blinded;
        public boolean charmed;
        public boolean deafened;
        public boolean frightened;
        public boolean grappled;
        public boolean incapacitated;
        public boolean invisible;
        public boolean paralyzed;
        public boolean petrified;
        public boolean poisoned;
        public boolean prone;
        public boolean restrained;
        public boolean stunned;
        public boolean unconscious;

        public boolean heroicInspiration;

        public ProficiencyData[] choiceToolProficiencies;
        public ProficiencyData[] skillSources;
        public SpellData[][] spells;
        public SpellData[][] cantrips;
        public ItemData[] items;

        public ItemData mainHand;
        public ItemData offHand;
        public ItemData armor;
        public ItemData shield;

        public TraitData[] traits;
    }

    public record ItemData(String nominative, int quantity) {
        public ItemData {
            if (quantity <= 0) quantity = 1; // older saves have no quantity -> Gson passes 0
        }
    }

    public record TraitData(String nominative, int level, int chargesLeft) {}

    public record ProficiencyData(String nominative, String group) {}

    public record SpellData(String nominative, String prepare, String[] focus, int ability, boolean limited) {
        public SpellData {
            if (prepare == null) prepare = "";
            if (focus == null) focus = new String[0];
        }
    }

    // Files

    public static boolean save(GameCharacter character, boolean newFile, Stage stage) {
        File file;
        String currentFilePath = character.getPath();
        if (!currentFilePath.isEmpty() && !newFile) {
            file = new File(currentFilePath);
        } else {
            FileChooser fileChooser = createFileChooser("SAVE_CHARACTER");
            String saveName = character.getSaveName().isEmpty() ? character.getName().get() : character.getSaveName();
            fileChooser.setInitialFileName(saveName + EXTENSION);
            file = fileChooser.showSaveDialog(stage);
            if (file == null) {
                return false; // cancelled
            }
        }

        try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            gson.toJson(toData(character), writer);
        } catch (IOException | JsonParseException e) {
            System.err.println("Error saving character: " + e.getMessage());
            return false;
        }

        // Only remember the file once it was actually written
        character.setPath(file.getAbsolutePath());
        character.setSaveName(file.getName().replace(EXTENSION, ""));
        return true;
    }

    public static GameCharacter load(Stage stage) {
        File file = createFileChooser("LOAD_CHARACTER").showOpenDialog(stage);
        if (file == null) {
            return null;
        }

        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            CharacterData data = gson.fromJson(reader, CharacterData.class);
            if (data == null) {
                System.err.println("Error loading character: file is empty or invalid JSON.");
                return null;
            }
            GameCharacter character = fromData(data);
            character.setPath(file.getAbsolutePath());
            character.setSaveName(file.getName().replace(EXTENSION, ""));
            return character;
        } catch (IOException | JsonParseException e) {
            System.err.println("Error loading character: " + e.getMessage());
            return null;
        }
    }

    private static FileChooser createFileChooser(String titleKey) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle(getTranslation(titleKey));
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter(getTranslation("CHARACTER_FILES"), "*" + EXTENSION)
        );

        // Start in the "saves" folder next to the program
        File savesDir = new File(System.getProperty("user.dir"), "saves");
        if (!savesDir.exists()) {
            savesDir.mkdirs();
        }
        fileChooser.setInitialDirectory(savesDir);
        return fileChooser;
    }

    // Character -> data

    public static CharacterData toData(GameCharacter character) {
        CharacterData data = new CharacterData();
        data.version = CURRENT_VERSION;

        data.name = character.getName().get();
        data.gender = character.getGender().get();
        data.species = character.getSpecies().get();
        data.lineage = character.getLineage().get();
        data.background = character.getBackground().get();
        data.alignment = character.getAlignment().get();
        data.size = character.getSize().get();
        data.languageOne = character.getLanguageOne().get();
        data.languageTwo = character.getLanguageTwo().get();
        data.generationMethod = character.getGenerationMethod().get();
        data.healthMethod = character.getHealthMethod().get();
        data.finesseAbility = character.getFinesseAbility().get();
        data.userDescription = character.getUserDescription().get();
        data.portrait = character.getPortrait().toMap();
        data.health = character.getHealth().get();
        data.customizedHealth = character.getCustomizedHealth().get();
        data.temporaryHP = character.getTemporaryHP().get();
        data.currentHealth = character.getCurrentHealth().get();
        data.customHealth = character.getCustomHealth().get();
        data.customAC = character.getCustomAC().get();
        data.exhaustion = character.getExhaustion().get();

        int abilityCount = character.getAbilityNames().length;
        data.abilityBases = new int[abilityCount];
        data.abilityPlusOnes = new boolean[abilityCount];
        data.abilityPlusTwos = new boolean[abilityCount];
        for (int i = 0; i < abilityCount; i++) {
            data.abilityBases[i] = character.getAbilityBase(i).get();
            data.abilityPlusOnes[i] = character.getAbilityPlusOne(i).get();
            data.abilityPlusTwos[i] = character.getAbilityPlusTwo(i).get();
        }

        data.skillSources = toProficiencyData(character.getSkillSources());
        int skillCount = character.getSkillNames().length;
        data.skillProficiencies = new boolean[skillCount];
        data.skillExpertises = new boolean[skillCount];
        data.customExpertises = new boolean[skillCount];
        data.customSkills = new boolean[skillCount];
        for (int i = 0; i < skillCount; i++) {
            data.skillProficiencies[i] = character.getSkillProficiency(i).get();
            data.skillExpertises[i] = character.getSkillExpertise(i).get();
            data.customSkills[i] = character.getCustomSkill(i).get();
            data.customExpertises[i] = character.getCustomExpertise(i).get();
        }

        int maxClasses = character.getMaxClasses();
        data.classes = new String[maxClasses];
        data.subclasses = new String[maxClasses];
        data.levelsShown = new String[maxClasses];
        data.feats = new String[maxClasses][character.getMaxFeats()];
        data.fightingStyles = new String[maxClasses][character.getMaxFightingStyles()];
        data.featOnes = new String[maxClasses][character.getMaxFeats()];
        data.featTwos = new String[maxClasses][character.getMaxFeats()];
        for (int i = 0; i < maxClasses; i++) {
            data.classes[i] = character.getClasse(i).get();
            data.subclasses[i] = character.getSubclass(i).get();
            data.levelsShown[i] = character.getLevelShown(i).get();
            for (int j = 0; j < character.getMaxFeats(); j++) {
                data.feats[i][j] = character.getFeat(i, j).get();
                data.featOnes[i][j] = character.getFeatOne(i, j).get();
                data.featTwos[i][j] = character.getFeatTwo(i, j).get();
            }
            for (int j = 0; j < character.getMaxFightingStyles(); j++) {
                data.fightingStyles[i][j] = character.getFightingStyle(i, j).get();
            }
        }

        data.weaponMasteries = new String[character.getMaxWeaponMasteries()];
        for (int i = 0; i < data.weaponMasteries.length; i++) {
            data.weaponMasteries[i] = character.getWeaponMastery(i).get();
        }

        int equipmentSlots = character.getMaxSets() + 1;
        data.classEquipment = new String[equipmentSlots];
        data.backgroundEquipment = new String[equipmentSlots];
        for (int i = 0; i < equipmentSlots; i++) {
            data.classEquipment[i] = character.getClassEquipment(i).get();
            data.backgroundEquipment[i] = character.getBackgroundEquipment(i).get();
        }

        data.moneys = new int[GameCharacter.COIN_TYPES];
        for (int i = 0; i < data.moneys.length; i++) {
            data.moneys[i] = character.getMoney(i).get();
        }

        data.availableSpellSlots = new int[GameCharacter.SPELL_LEVELS];
        for (int i = 0; i < data.availableSpellSlots.length; i++) {
            data.availableSpellSlots[i] = character.getAvailableSpellSlot(i).get();
        }

        data.blinded = character.getBlinded().get();
        data.charmed = character.getCharmed().get();
        data.deafened = character.getDeafened().get();
        data.frightened = character.getFrightened().get();
        data.grappled = character.getGrappled().get();
        data.incapacitated = character.getIncapacitated().get();
        data.invisible = character.getInvisible().get();
        data.paralyzed = character.getParalyzed().get();
        data.petrified = character.getPetrified().get();
        data.poisoned = character.getPoisoned().get();
        data.prone = character.getProne().get();
        data.restrained = character.getRestrained().get();
        data.stunned = character.getStunned().get();
        data.unconscious = character.getUnconscious().get();
        data.heroicInspiration = character.getHeroicInspiration().get();

        data.choiceToolProficiencies = toProficiencyData(character.getChoiceToolProficiencies());

        data.items = character.getItems().getList().stream()
            .map(item -> new ItemData(item.getName(), item.getQuantity()))
            .toArray(ItemData[]::new);
        data.mainHand = new ItemData(character.getMainHand().get().getNominative(), 1);
        data.offHand = new ItemData(character.getOffHand().get().getNominative(), 1);
        data.armor = new ItemData(character.getArmor().get().getNominative(), 1);
        data.shield = new ItemData(character.getShield().get().getNominative(), 1);

        data.traits = character.getTraits().getList().stream()
            .map(trait -> new TraitData(trait.getNominative(), trait.getLevel().get(), trait.getChargesLeft().get()))
            .toArray(TraitData[]::new);

        data.spells = toSpellData(character.getSpells());
        data.cantrips = toSpellData(character.getCantrips());
        return data;
    }

    private static ProficiencyData[] toProficiencyData(CustomObservableList<Proficiency> proficiencies) {
        return proficiencies.getList().stream()
            .map(p -> new ProficiencyData(p.getName(), p.getGroup()))
            .toArray(ProficiencyData[]::new);
    }

    private static SpellData[][] toSpellData(CustomObservableList<CustomObservableList<Spell>> spellsPerClass) {
        return spellsPerClass.getList().stream()
            .map(spells -> spells.getList().stream()
                .map(s -> new SpellData(s.getNominative(), s.getPrepare(), s.getFocus(), s.getAbility(), s.getLimited()))
                .toArray(SpellData[]::new))
            .toArray(SpellData[][]::new);
    }

    // Data -> character

    /**
     * Rebuilds a character. The order matters: values that make GameCharacter rebuild other values
     * (species, background, classes, levels...) come first, the values those rebuilds would
     * overwrite come after, and the "current state" (HP, slots, conditions) comes last.
     */
    public static GameCharacter fromData(CharacterData data) {
        GameCharacter character = new GameCharacter();

        // 1. Identity: these drive sizes, lineages, traits, background bonuses and tools
        character.getSpecies().set(orDefault(data.species, "RANDOM"));
        character.getLineage().set(orDefault(data.lineage, "RANDOM"));
        character.getSize().set(orDefault(data.size, ""));
        character.getBackground().set(orDefault(data.background, "RANDOM"));
        character.getAlignment().set(orDefault(data.alignment, "RANDOM"));
        character.getGender().set(orDefault(data.gender, "RANDOM"));
        character.getLanguageOne().set(orDefault(data.languageOne, "RANDOM"));
        character.getLanguageTwo().set(orDefault(data.languageTwo, "RANDOM"));
        character.getName().set(orDefault(data.name, ""));
        character.getFinesseAbility().set(orDefault(data.finesseAbility, "BEST_ONE"));
        character.getUserDescription().set(orDefault(data.userDescription, ""));
        character.getPortrait().setAll(data.portrait);

        // 2. Ability scores (the generation method resets the bases, so it goes first)
        character.getGenerationMethod().set(orDefault(data.generationMethod, "CUSTOM"));
        for (int i = 0; i < count(data.abilityBases, character.getAbilityNames().length); i++) {
            character.getAbilityBase(i).set(data.abilityBases[i]);
        }
        for (int i = 0; i < count(data.abilityPlusOnes, character.getAbilityNames().length); i++) {
            character.getAbilityPlusOne(i).set(data.abilityPlusOnes[i]);
        }
        for (int i = 0; i < count(data.abilityPlusTwos, character.getAbilityNames().length); i++) {
            character.getAbilityPlusTwo(i).set(data.abilityPlusTwos[i]);
        }

        // 3. Classes: subclass after class (the class resets it), level after both
        for (int i = 0; i < count(data.classes, character.getMaxClasses()); i++) {
            character.getClasse(i).set(orDefault(data.classes[i], i == 0 ? "RANDOM" : "NONE"));
            if (i < count(data.subclasses, character.getMaxClasses())) {
                character.getSubclass(i).set(orDefault(data.subclasses[i], "RANDOM"));
            }
            if (i < count(data.levelsShown, character.getMaxClasses())) {
                character.getLevelShown(i).set(orDefault(data.levelsShown[i], "RANDOM"));
            }
        }

        // 4. Choices that depend on classes and levels (a feat resets its ability choices, so it goes first)
        for (int i = 0; i < count(data.feats, character.getMaxClasses()); i++) {
            for (int j = 0; j < count(data.feats[i], character.getMaxFeats()); j++) {
                character.getFeat(i, j).set(orDefault(data.feats[i][j], "RANDOM"));
                if (data.featOnes != null && i < data.featOnes.length && j < count(data.featOnes[i], character.getMaxFeats())) {
                    character.getFeatOne(i, j).set(orDefault(data.featOnes[i][j], "NONE"));
                }
                if (data.featTwos != null && i < data.featTwos.length && j < count(data.featTwos[i], character.getMaxFeats())) {
                    character.getFeatTwo(i, j).set(orDefault(data.featTwos[i][j], "NONE"));
                }
            }
        }
        for (int i = 0; i < count(data.fightingStyles, character.getMaxClasses()); i++) {
            for (int j = 0; j < count(data.fightingStyles[i], character.getMaxFightingStyles()); j++) {
                character.getFightingStyle(i, j).set(orDefault(data.fightingStyles[i][j], "RANDOM"));
            }
        }
        for (int i = 0; i < count(data.weaponMasteries, character.getMaxWeaponMasteries()); i++) {
            character.getWeaponMastery(i).set(orDefault(data.weaponMasteries[i], "RANDOM"));
        }

        // 5. Skills: custom flags change what is selectable, then the sources, then the choices
        int skillCount = character.getSkillNames().length;
        for (int i = 0; i < count(data.customSkills, skillCount); i++) {
            character.getCustomSkill(i).set(data.customSkills[i]);
        }
        for (int i = 0; i < count(data.customExpertises, skillCount); i++) {
            character.getCustomExpertise(i).set(data.customExpertises[i]);
        }
        if (data.skillSources != null) {
            character.getSkillSources().setAll(toProficiencies(data.skillSources));
        }
        for (int i = 0; i < count(data.skillProficiencies, skillCount); i++) {
            character.getSkillProficiency(i).set(data.skillProficiencies[i]);
        }
        for (int i = 0; i < count(data.skillExpertises, skillCount); i++) {
            character.getSkillExpertise(i).set(data.skillExpertises[i]);
        }

        // 6. Tools (rebuilt from background and classes in step 1 and 3)
        if (data.choiceToolProficiencies != null) {
            character.getChoiceToolProficiencies().setAll(toProficiencies(data.choiceToolProficiencies));
        }

        // 7. Equipment and money
        for (int i = 0; i < count(data.classEquipment, character.getMaxSets() + 1); i++) {
            character.getClassEquipment(i).set(orDefault(data.classEquipment[i], "RANDOM"));
        }
        for (int i = 0; i < count(data.backgroundEquipment, character.getMaxSets() + 1); i++) {
            character.getBackgroundEquipment(i).set(orDefault(data.backgroundEquipment[i], "RANDOM"));
        }
        if (data.items != null) {
            character.getItems().setAll(Arrays.stream(data.items)
                .map(item -> new Item(item.nominative(), item.quantity()))
                .toList());
        }
        setItem(character.getMainHand(), data.mainHand);
        setItem(character.getOffHand(), data.offHand);
        setItem(character.getArmor(), data.armor);
        setItem(character.getShield(), data.shield);
        for (int i = 0; i < count(data.moneys, GameCharacter.COIN_TYPES); i++) {
            character.getMoney(i).set(data.moneys[i]);
        }

        // 8. Spells (the selectable lists were rebuilt in step 3)
        setSpells(character.getSpells(), data.spells);
        setSpells(character.getCantrips(), data.cantrips);

        // 9. Health settings (after levels and CON, which change the derived maximum)
        character.getHealthMethod().set(orDefault(data.healthMethod, "MEDIUM_HP"));
        character.getCustomHealth().set(data.customHealth);
        character.getCustomAC().set(data.customAC);
        character.getCustomizedHealth().set(data.customizedHealth);
        if ("CUSTOM".equals(character.getHealthMethod().get()) && character.getHealth().get() != data.health) {
            // Older saves stored a custom maximum only as "health": keep it
            int derivedWithoutCustomized = character.getHealth().get() - character.getCustomizedHealth().get();
            character.getCustomizedHealth().set(data.health - derivedWithoutCustomized);
        }

        // 10. Current state, last, so nothing above changes it again
        restoreTraitCharges(character, data.traits);
        for (int i = 0; i < count(data.availableSpellSlots, GameCharacter.SPELL_LEVELS); i++) {
            character.getAvailableSpellSlot(i).set(data.availableSpellSlots[i]);
        }
        character.getExhaustion().set(data.exhaustion);
        character.getBlinded().set(data.blinded);
        character.getCharmed().set(data.charmed);
        character.getDeafened().set(data.deafened);
        character.getFrightened().set(data.frightened);
        character.getGrappled().set(data.grappled);
        character.getIncapacitated().set(data.incapacitated);
        character.getInvisible().set(data.invisible);
        character.getParalyzed().set(data.paralyzed);
        character.getPetrified().set(data.petrified);
        character.getPoisoned().set(data.poisoned);
        character.getRestrained().set(data.restrained);
        character.getStunned().set(data.stunned);
        character.getUnconscious().set(data.unconscious);
        character.getProne().set(data.prone); // after unconscious, which forces prone
        character.getHeroicInspiration().set(data.heroicInspiration);
        character.getTemporaryHP().set(data.temporaryHP);
        character.getCurrentHealth().set(data.currentHealth);

        return character;
    }

    private static List<Proficiency> toProficiencies(ProficiencyData[] data) {
        return Arrays.stream(data)
            .map(p -> new Proficiency(p.nominative(), p.group()))
            .toList();
    }

    private static void setItem(ObservableItem target, ItemData data) {
        if (data != null && data.nominative() != null) {
            target.set(new Item(data.nominative()));
        }
    }

    private static void setSpells(CustomObservableList<CustomObservableList<Spell>> target, SpellData[][] data) {
        for (int i = 0; i < count(data, target.size()); i++) {
            if (data[i] == null) {
                continue;
            }
            target.getList().get(i).setAll(Arrays.stream(data[i])
                .map(s -> new Spell(s.nominative(), s.prepare(), s.focus(), s.ability(), s.limited()))
                .toList());
        }
    }

    /**
     * The traits themselves are rebuilt by GameCharacter from species, classes and feats
     * (and stay linked to the class levels); only the remaining charges come from the file.
     */
    private static void restoreTraitCharges(GameCharacter character, TraitData[] data) {
        if (data == null) {
            return;
        }
        for (TraitData saved : data) {
            for (Trait trait : character.getTraits().getList()) {
                if (trait.getNominative().equals(saved.nominative()) && trait.getLevel().get() == saved.level()) {
                    trait.getChargesLeft().set(Math.min(saved.chargesLeft(), trait.getCharge().get()));
                    break;
                }
            }
        }
    }

    // Helpers

    /** Number of entries to read: the array length, capped at max; 0 if the field is missing. */
    private static int count(Object array, int max) {
        return array == null ? 0 : Math.min(java.lang.reflect.Array.getLength(array), max);
    }

    private static String orDefault(String value, String fallback) {
        return value != null ? value : fallback;
    }

    private static String getTranslation(String key) {
        return TranslationManager.getTranslation(key);
    }
}
