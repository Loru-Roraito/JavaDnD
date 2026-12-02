package com.dnd.backend;

import static com.dnd.utils.Keys.CUSTOM;
import static com.dnd.utils.Keys.EPIC_BOON;
import static com.dnd.utils.Keys.GOLD;
import static com.dnd.utils.Keys.NONE;
import static com.dnd.utils.Keys.RANDOM;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.dnd.utils.Numbers;
import com.dnd.utils.ThrowManager;
import com.dnd.utils.items.Item;
import com.dnd.utils.items.Proficiency;
import com.dnd.utils.items.Spell;
import com.dnd.utils.items.Trait;
import com.dnd.utils.observables.CustomObservableList;
import com.dnd.utils.observables.ObservableBoolean;
import com.dnd.utils.observables.ObservableInteger;
import com.dnd.utils.observables.ObservableItem;
import com.dnd.utils.observables.ObservableString;

import javafx.stage.Stage;

/*
    How to add a field to GameCharacter:
     - Declare it here
     - Share it with ViewModel
     - If independent, it must be insertend in GameCharacter.fill() and in CharacterSerializer
 */
public class GameCharacter {
    private final ObservableItem mainHand = new ObservableItem(new Item("UNARMED_STRIKE"));
    private final ObservableItem offHand = new ObservableItem(new Item(NONE));
    private final ObservableItem armor = new ObservableItem(new Item(NONE));
    private final ObservableItem shield = new ObservableItem(new Item(NONE));

    private String path = "";
    private static final GroupManager GROUPS = GroupManager.getInstance();
    private static final SpellManager SPELLS = SpellManager.getInstance();
    private static final ItemManager ITEMS = ItemManager.getInstance();

    private static final String[] SKILL_NAMES = GROUPS.getStrings("skills");
    private static final String[] ABILITY_NAMES = GROUPS.getStrings("abilities");
    private static final int[] SKILL_ABILITIES = Arrays.stream(SKILL_NAMES)
        .mapToInt(skill -> GROUPS.getInt("skills", skill, "ability"))
        .toArray();
    private static final Set<String> SETS = Set.of(GROUPS.getStrings("sets"));

    // Ability indices, in the order of groups.json "abilities"
    public static final int STR = getAbilityIndex("STRENGTH");
    public static final int DEX = getAbilityIndex("DEXTERITY");
    public static final int CON = getAbilityIndex("CONSTITUTION");

    /** Copper, silver, electrum, gold, platinum. */
    public static final int COIN_TYPES = 5;
    public static final int SPELL_LEVELS = 9;

    private static final int MAX_LINEAGES = GROUPS.getInt("max_lineages");
    private static final int MAX_FEATS = GROUPS.getInt("max_feats");
    private static final int MAX_FIGHTING_STYLES = GROUPS.getInt("max_fighting_styles");
    private static final int MAX_SETS = GROUPS.getInt("max_sets");
    private static final int MAX_CLASSES = GROUPS.getInt("max_classes");
    private static final int MAX_WEAPON_MASTERIES = GROUPS.getInt("max_weapon_masteries");
    private static final int[] STANDARD_ARRAY = {15, 14, 13, 12, 10, 8};

    private final ObservableString userDescription = new ObservableString("");
    private final ObservableString finesseAbility = new ObservableString("BEST_ONE");
    private final ObservableString saveName = new ObservableString("");
    private final ObservableString creatureType = new ObservableString("");
    private final ObservableString languageOne = new ObservableString(RANDOM);
    private final ObservableString languageTwo = new ObservableString(RANDOM);
    private final ObservableString height = new ObservableString("");
    private final ObservableString weight = new ObservableString("");
    private final Portrait portrait = new Portrait();
    private final ObservableString name = new ObservableString("");
    private final ObservableString gender = new ObservableString(RANDOM);
    private final ObservableString lineage = new ObservableString(RANDOM);
    private final ObservableString alignment = new ObservableString(RANDOM);
    private final ObservableString generationMethod = new ObservableString("STANDARD_ARRAY");
    private final ObservableString healthMethod = new ObservableString("MEDIUM_HP");
    private final ObservableString species = new ObservableString(RANDOM);
    private final ObservableString background = new ObservableString(RANDOM);
    private final ObservableString size = new ObservableString("");
    private final ObservableString originFeat = new ObservableString("");
    private final ObservableString currentHealthShown = new ObservableString("1");
    private final ObservableString customHealthShown = new ObservableString("0");
    private final ObservableString customACShown = new ObservableString("0");
    private final ObservableString temporaryHPShown = new ObservableString("0");
    private final ObservableString[] spellcastingAbilities;
    private final ObservableString[] moneysShown = new ObservableString[COIN_TYPES];
    private final ObservableString[] classes;
    private final ObservableString[] subclasses;
    private final ObservableString[] levelsShown;
    private final ObservableString[] selectableSizes;
    private final ObservableString[] selectableLineages;
    private final ObservableString[] abilityBasesShown;
    private final ObservableString[] classEquipment;
    private final ObservableString[] backgroundEquipment;
    private final ObservableString[] weaponMasteries;
    private final ObservableString[][] feats;
    private final ObservableString[][] fightingStyles;
    private final ObservableString[][] featOnes;
    private final ObservableString[][] featTwos;
    private final ObservableString[][][] featsAbilities;

    private final CustomObservableList<Proficiency> choiceToolProficiencies = new CustomObservableList<>();
    private final CustomObservableList<Proficiency> skillSources = new CustomObservableList<>();
    private final CustomObservableList<String> selectableAbilities = new CustomObservableList<>();
    private final CustomObservableList<String> selectableClasses = new CustomObservableList<>();
    private final CustomObservableList<String> mainClasses = new CustomObservableList<>();
    private final CustomObservableList<Trait> traits = new CustomObservableList<>();
    private final CustomObservableList<String> weaponProficiencies = new CustomObservableList<>();
    private final CustomObservableList<String> armorProficiencies = new CustomObservableList<>();
    private final CustomObservableList<String> toolProficiencies = new CustomObservableList<>();
    private final CustomObservableList<String> totalToolProficiencies = new CustomObservableList<>();
    private final CustomObservableList<String> selectableLanguages = new CustomObservableList<>();
    private final CustomObservableList<String> selectableWeaponMasteries = new CustomObservableList<>();
    private final CustomObservableList<CustomObservableList<String>> selectableSubclasses = new CustomObservableList<>();
    private final CustomObservableList<CustomObservableList<String>> possibleFeats = new CustomObservableList<>();
    private final CustomObservableList<CustomObservableList<String>> selectableFeats = new CustomObservableList<>();
    private final CustomObservableList<CustomObservableList<String>> selectableFightingStyles = new CustomObservableList<>();
    private final CustomObservableList<CustomObservableList<Spell>> selectableCantrips = new CustomObservableList<>();
    private final CustomObservableList<CustomObservableList<Spell>> selectableSpells = new CustomObservableList<>();
    private final CustomObservableList<CustomObservableList<Spell>> spells = new CustomObservableList<>();
    private final CustomObservableList<CustomObservableList<Spell>> cantrips = new CustomObservableList<>();
    private final CustomObservableList<Item> items = new CustomObservableList<>();


    private final ObservableInteger customizedHealth = new ObservableInteger(0);
    private final ObservableInteger totalLevel = new ObservableInteger(0);
    private final ObservableInteger initiativeBonus = new ObservableInteger(0);
    private final ObservableInteger proficiencyBonus = new ObservableInteger(2);
    private final ObservableInteger speed = new ObservableInteger(30);
    private final ObservableInteger darkvision = new ObservableInteger(60);
    private final ObservableInteger armorClass = new ObservableInteger(10);
    private final ObservableInteger passivePerception = new ObservableInteger(10);
    private final ObservableInteger health = new ObservableInteger(1);
    private final ObservableInteger temporaryHP = new ObservableInteger(0);
    private final ObservableInteger currentHealth = new ObservableInteger(1);
    private final ObservableInteger customHealth = new ObservableInteger(0);
    private final ObservableInteger customAC = new ObservableInteger(0);
    private final ObservableInteger fixedHealth = new ObservableInteger(0);
    private final ObservableInteger givenBonuses = new ObservableInteger(0);
    private final ObservableInteger generationPoints = new ObservableInteger(0);
    private final ObservableInteger exhaustion = new ObservableInteger(0);
    private final ObservableInteger availableWeaponMasteries = new ObservableInteger(0);
    private final ObservableInteger[] spellcastingAbilityModifiers;
    private final ObservableInteger[] spellcastingAttackModifiers;
    private final ObservableInteger[] spellcastingSaveDCs;
    private final ObservableInteger[] maxSpells;
    private final ObservableInteger[] maxCantrips;
    private final ObservableInteger[] availableFeats;
    private final ObservableInteger[] availableFightingStyles;
    private final ObservableInteger[] hitDies;
    private final ObservableInteger[] levels;
    private final ObservableInteger[] abilityBases;
    private final ObservableInteger[] abilities;
    private final ObservableInteger[] abilityModifiers;
    private final ObservableInteger[] savingThrowBonuses;
    private final ObservableInteger[] savingThrowModifiers;
    private final ObservableInteger[] skillBonuses;
    private final ObservableInteger[] skillModifiers;
    private final ObservableInteger[] moneys = new ObservableInteger[COIN_TYPES];
    private final ObservableInteger[] spellSlots = new ObservableInteger[SPELL_LEVELS];
    private final ObservableInteger[] availableSpellSlots = new ObservableInteger[SPELL_LEVELS];
    private final ObservableInteger[] maximumHitDies = new ObservableInteger[4];
    private final ObservableInteger[] availableHitDies = new ObservableInteger[4];

    private final ObservableBoolean heroicInspiration = new ObservableBoolean(false);

    private final ObservableBoolean shortResting = new ObservableBoolean(false);
    private final ObservableBoolean longResting = new ObservableBoolean(false);
    private final ObservableBoolean blinded = new ObservableBoolean(false);
    private final ObservableBoolean charmed = new ObservableBoolean(false);
    private final ObservableBoolean deafened = new ObservableBoolean(false);
    private final ObservableBoolean frightened = new ObservableBoolean(false);
    private final ObservableBoolean grappled = new ObservableBoolean(false);
    private final ObservableBoolean incapacitated = new ObservableBoolean(false);
    private final ObservableBoolean incapacitation = new ObservableBoolean(false);
    private final ObservableBoolean invisible = new ObservableBoolean(false);
    private final ObservableBoolean paralyzed = new ObservableBoolean(false);
    private final ObservableBoolean petrified = new ObservableBoolean(false);
    private final ObservableBoolean poisoned = new ObservableBoolean(false);
    private final ObservableBoolean prone = new ObservableBoolean(false);
    private final ObservableBoolean proneness = new ObservableBoolean(false);
    private final ObservableBoolean restrained = new ObservableBoolean(false);
    private final ObservableBoolean stunned = new ObservableBoolean(false);
    private final ObservableBoolean unconscious = new ObservableBoolean(false);
    private final ObservableBoolean hasShieldProficiency = new ObservableBoolean(false);
    private final ObservableBoolean hasArmorProficiency = new ObservableBoolean(false);
    private final ObservableBoolean hasMainProficiency = new ObservableBoolean(false);
    private final ObservableBoolean hasOffProficiency = new ObservableBoolean(false);

    private final ObservableBoolean[] availableSkills;
    private final ObservableBoolean[] availableExpertises;
    private final ObservableBoolean[] abilityPlusOnes;
    private final ObservableBoolean[] abilityPlusTwos;
    private final ObservableBoolean[] fixedSkills;
    private final ObservableBoolean[] fixedExpertises;
    private final ObservableBoolean[] customSkills;
    private final ObservableBoolean[] customExpertises;
    private final ObservableBoolean[] savingThrowProficiencies;
    private final ObservableBoolean[] availablePluses;
    private final ObservableBoolean[] availableMinuses;
    private final ObservableBoolean[] availablePlusOnes;
    private final ObservableBoolean[] availablePlusTwos;
    private final ObservableBoolean[] skillProficiencies;
    private final ObservableBoolean[] skillExpertises;

    public GameCharacter() {
        int skillCount = SKILL_NAMES.length;
        int abilityCount = ABILITY_NAMES.length;

        // Initialize with default values
        abilityBases = new ObservableInteger[abilityCount];
        abilities = new ObservableInteger[abilityCount];
        abilityModifiers = new ObservableInteger[abilityCount];
        savingThrowBonuses = new ObservableInteger[abilityCount];
        savingThrowModifiers = new ObservableInteger[abilityCount];
        skillBonuses = new ObservableInteger[skillCount];
        skillModifiers = new ObservableInteger[skillCount];

        abilityPlusOnes = new ObservableBoolean[abilityCount];
        abilityPlusTwos = new ObservableBoolean[abilityCount];
        savingThrowProficiencies = new ObservableBoolean[abilityCount];
        skillProficiencies = new ObservableBoolean[skillCount];
        customSkills = new ObservableBoolean[skillCount];
        customExpertises = new ObservableBoolean[skillCount];
        skillExpertises = new ObservableBoolean[skillCount];

        abilityBasesShown = new ObservableString[abilityCount];

        availableSkills = new ObservableBoolean[skillCount];
        availableExpertises = new ObservableBoolean[skillCount];
        fixedSkills = new ObservableBoolean[skillCount];
        fixedExpertises = new ObservableBoolean[skillCount];

        classes = new ObservableString[MAX_CLASSES];
        subclasses = new ObservableString[MAX_CLASSES];
        levelsShown = new ObservableString[MAX_CLASSES];
        levels = new ObservableInteger[MAX_CLASSES];
        hitDies = new ObservableInteger[MAX_CLASSES];
        availableFeats = new ObservableInteger[MAX_CLASSES];
        availableFightingStyles = new ObservableInteger[MAX_CLASSES];
        maxSpells = new ObservableInteger[MAX_CLASSES];
        maxCantrips = new ObservableInteger[MAX_CLASSES];
        spellcastingAbilities = new ObservableString[MAX_CLASSES];
        spellcastingAbilityModifiers = new ObservableInteger[MAX_CLASSES];
        spellcastingAttackModifiers = new ObservableInteger[MAX_CLASSES];
        spellcastingSaveDCs = new ObservableInteger[MAX_CLASSES];

        for (int i = 0; i < MAX_CLASSES; i++) {
            spells.add(new CustomObservableList<>());
            cantrips.add(new CustomObservableList<>());
        }

        classes[0] = new ObservableString(RANDOM);
        subclasses[0] = new ObservableString(RANDOM);
        levelsShown[0] = new ObservableString(RANDOM);
        levels[0] = new ObservableInteger(0);
        hitDies[0] = new ObservableInteger(0);
        availableFeats[0] = new ObservableInteger(0);
        availableFightingStyles[0] = new ObservableInteger(0);
        maxSpells[0] = new ObservableInteger(0);
        maxCantrips[0] = new ObservableInteger(0);
        spellcastingAbilities[0] = new ObservableString("");
        spellcastingAbilityModifiers[0] = new ObservableInteger(0);
        spellcastingAttackModifiers[0] = new ObservableInteger(0);
        spellcastingSaveDCs[0] = new ObservableInteger(0);

        for (int i = 1; i < MAX_CLASSES; i++) {
            classes[i] = new ObservableString(NONE);
            subclasses[i] = new ObservableString(RANDOM);
            levelsShown[i] = new ObservableString(RANDOM);
            levels[i] = new ObservableInteger(0);
            hitDies[i] = new ObservableInteger(0);
            availableFeats[i] = new ObservableInteger(0);
            availableFightingStyles[i] = new ObservableInteger(0);
            maxSpells[i] = new ObservableInteger(0);
            maxCantrips[i] = new ObservableInteger(0);
            spellcastingAbilities[i] = new ObservableString(NONE);
            spellcastingAbilityModifiers[i] = new ObservableInteger(0);
            spellcastingAttackModifiers[i] = new ObservableInteger(0);
            spellcastingSaveDCs[i] = new ObservableInteger(0);
        }

        weaponMasteries = new ObservableString[MAX_WEAPON_MASTERIES];
        for (int i = 0; i < MAX_WEAPON_MASTERIES; i++) {
            weaponMasteries[i] = new ObservableString(RANDOM);
        }
        bindWeaponMasteries();

        for (int i = 0; i < maximumHitDies.length; i++) {
            maximumHitDies[i] = new ObservableInteger(0);
            availableHitDies[i] = new ObservableInteger(0);
        }

        bindLevel();
        bindProficiencyBonus();

        bindLanguages();

        availablePlusOnes = new ObservableBoolean[abilityCount];
        availablePlusTwos = new ObservableBoolean[abilityCount];
        availablePluses = new ObservableBoolean[abilityCount];
        availableMinuses = new ObservableBoolean[abilityCount];

        for (int i = 0; i < abilityBases.length; i++) {
            // Initialize each ability with a default value of 10
            abilityBases[i] = new ObservableInteger(0);
            abilities[i] = new ObservableInteger(10);
            abilityModifiers[i] = new ObservableInteger(0);

            savingThrowBonuses[i] = new ObservableInteger(0);
            savingThrowModifiers[i] = new ObservableInteger(0);

            abilityBasesShown[i] = new ObservableString(RANDOM);

            abilityPlusOnes[i] = new ObservableBoolean(false);
            abilityPlusTwos[i] = new ObservableBoolean(false);

            availablePlusOnes[i] = new ObservableBoolean(false);
            availablePlusTwos[i] = new ObservableBoolean(false);

            availablePluses[i] = new ObservableBoolean(false);
            availableMinuses[i] = new ObservableBoolean(false);

            savingThrowProficiencies[i] = new ObservableBoolean(false);
        }

        for (int i = 0; i < abilityBases.length; i++) {
            bindAbilityBase(i);

            bindAvailablePlusOne(i);
            bindAvailablePlusTwo(i);

            bindAvailablePluses(i);
            bindAvailableMinuses(i);
        }

        feats = new ObservableString[MAX_CLASSES][MAX_FEATS];
        fightingStyles = new ObservableString[MAX_CLASSES][MAX_FIGHTING_STYLES];
        featOnes = new ObservableString[MAX_CLASSES][MAX_FEATS];
        featTwos = new ObservableString[MAX_CLASSES][MAX_FEATS];
        featsAbilities = new ObservableString[MAX_CLASSES][MAX_FEATS][abilityCount];
        for (int i = 0; i < MAX_CLASSES; i++) {
            for (int j = 0; j < MAX_FEATS; j++) {
                feats[i][j] = new ObservableString(RANDOM);
                featOnes[i][j] = new ObservableString(NONE);
                featTwos[i][j] = new ObservableString(NONE);
                for (int k = 0; k < abilityCount; k++) {
                    featsAbilities[i][j][k] = new ObservableString("");
                }
            }

            for (int j = 0; j < MAX_FIGHTING_STYLES; j++) {
                fightingStyles[i][j] = new ObservableString(RANDOM);
            }
        }

        bindFeatsAbilities();

        classEquipment = new ObservableString[MAX_SETS + 1];
        backgroundEquipment = new ObservableString[MAX_SETS + 1];

        for (int i = 0; i < MAX_SETS + 1; i++) {
            classEquipment[i] = new ObservableString(RANDOM);
            backgroundEquipment[i] = new ObservableString(RANDOM);
        }

        for (int i = 0; i < abilityBases.length; i++) {
            bindFinalAbility(i);
            bindAbilityModifier(i);
        }

        bindGivenBonuses();

        bindSelectableSubclasses();

        bindSelectableClasses();

        for (int i = 0; i < abilityBases.length; i++) {
            bindSavingThrowProficiencies(i);

            bindSavingThrowBonus(i);
            bindSavingThrowModifier(i);
        }

        for (int i = 0; i < skillBonuses.length; i++) {
            skillBonuses[i] = new ObservableInteger(0);
            skillModifiers[i] = new ObservableInteger(0);
            skillProficiencies[i] = new ObservableBoolean(false);
            customSkills[i] = new ObservableBoolean(false);
            customExpertises[i] = new ObservableBoolean(false);
            skillExpertises[i] = new ObservableBoolean(false);
            availableSkills[i] = new ObservableBoolean(false);
            availableExpertises[i] = new ObservableBoolean(false);
            fixedSkills[i] = new ObservableBoolean(false);
            fixedExpertises[i] = new ObservableBoolean(false);

            bindSkillProficiency(i);
            bindSkillBonus(i);
            bindSkillModifier(i);
        }
        bindFixedSkills();
        bindFixedExpertises();
        bindSkills();

        selectableLineages = new ObservableString[MAX_LINEAGES];
        bindselectableLineages();

        bindGenerationPoints();
        bindGenerationMethod();

        bindSpeed();
        bindDarkvision();
        bindArmorClass();
        bindInitiativeBonus();
        bindPassivePerception();

        bindHitDie();
        bindHealth();
        bindCreatureType();

        selectableSizes = new ObservableString[2];
        bindselectableSizes();

        bindAvailableFeats();
        bindFeatOnesTwos();

        bindOriginFeat();

        bindChoiceToolProficiencies();

        bindWeaponProficiencies();
        bindArmorProficiencies();
        bindToolProficiencies();

        bindClassEquipment();
        bindBackgroundEquipment();

        bindFightingStyles();

        bindSelectableFeats();
        bindIncapacitated();
        bindProne();

        bindTraits();

        for (int i = 0; i < COIN_TYPES; i++) {
            moneys[i] = new ObservableInteger(0);
            moneysShown[i] = new ObservableString("0");
        }

        bindMoneys();

        for (int i = 0; i < SPELL_LEVELS; i++) {
            spellSlots[i] = new ObservableInteger(0);
            availableSpellSlots[i] = new ObservableInteger(0);
        }

        bindSpells();
        bindMaxSpells();
        bindSpellcastingAbility();

        bindSubclass();

        bindHasProficiencies();
    }

    // Getters
    public String[] getSkillNames() {
        return SKILL_NAMES;
    }

    public String[] getAbilityNames() {
        return ABILITY_NAMES;
    }

    public ObservableString getAvailableSize(int index) {
        return selectableSizes[index];
    }

    public ObservableString getSize() {
        return size;
    }

    public ObservableString getCreatureType() {
        return creatureType;
    }

    public ObservableString getName() {
        return name;
    }

    public ObservableString getLanguageOne() {
        return languageOne;
    }

    public ObservableString getLanguageTwo() {
        return languageTwo;
    }

    public ObservableString getHeight() {
        return height;
    }

    public ObservableString getWeight() {
        return weight;
    }

    public Portrait getPortrait() {
        return portrait;
    }

    /** Picks new random colors and features for the portrait. */
    public void randomizePortrait() {
        PortraitCatalog.randomize(portrait, species.get(), gender.get());
    }

    public ObservableString getGender() {
        return gender;
    }

    public ObservableString getSubclass(int index) {
        return subclasses[index];
    }

    public ObservableString getLineage() {
        return lineage;
    }

    public ObservableString getAlignment() {
        return alignment;
    }

    public ObservableString getGenerationMethod() {
        return generationMethod;
    }

    public ObservableString getHealthMethod() {
        return healthMethod;
    }

    public ObservableString getSpellcastingAbility(int index) {
        return spellcastingAbilities[index];
    }

    public ObservableInteger getSpellcastingAbilityModifier(int index) {
        return spellcastingAbilityModifiers[index];
    }

    public ObservableInteger getSpellcastingAttackModifier(int index) {
        return spellcastingAttackModifiers[index];
    }

    public ObservableInteger getSpellcastingSaveDC(int index) {
        return spellcastingSaveDCs[index];
    }

    public ObservableString getOriginFeat() {
        return originFeat;
    }

    public ObservableString getLevelShown(int index) {
        return levelsShown[index];
    }

    public ObservableString getCurrentHealthShown() {
        return currentHealthShown;
    }

    public ObservableString getCustomHealthShown() {
        return customHealthShown;
    }

    public ObservableString getCustomACShown() {
        return customACShown;
    }

    public ObservableString getTemporaryHPShown() {
        return temporaryHPShown;
    }

    public ObservableInteger getLevel(int index) {
        return levels[index];
    }

    public ObservableInteger getTotalLevel() {
        return totalLevel;
    }

    public ObservableString getClasse(int index) {
        return classes[index];
    }

    public ObservableString getSpecies() {
        return species;
    }

    public ObservableString getBackground() {
        return background;
    }

    public CustomObservableList<String> getSelectableLanguages() {
        return selectableLanguages;
    }

    public CustomObservableList<String> getSelectableWeaponMasteries() {
        return selectableWeaponMasteries;
    }

    public CustomObservableList<String> getSelectableClasses() {
        return selectableClasses;
    }

    public CustomObservableList<String> getMainClasses() {
        return mainClasses;
    }

    public ObservableString getSelectableLineage(int index) {
        return selectableLineages[index];
    }

    public ObservableString getAbilityBasesShown(int index) {
        return abilityBasesShown[index];
    }

    public ObservableString getFeat(int classIndex, int featIndex) {
        return feats[classIndex][featIndex];
    }

    public ObservableString getFightingStyle(int classIndex, int featIndex) {
        return fightingStyles[classIndex][featIndex];
    }

    public ObservableString getFeatOne(int classIndex, int index) {
        return featOnes[classIndex][index];
    }

    public ObservableString getFeatTwo(int classIndex, int index) {
        return featTwos[classIndex][index];
    }

    public ObservableString getFeatAbility(int classIndex, int featIndex, int abilityIndex) {
        return featsAbilities[classIndex][featIndex][abilityIndex];
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public ObservableString getUserDescription() {
        return userDescription;
    }

    public ObservableString getFinesseAbility() {
        return finesseAbility;
    }

    public String getSaveName() {
        return saveName.get();
    }

    public void setSaveName(String saveName) {
        this.saveName.set(saveName);
    }

    public ObservableString getSaveNameProperty() {
        return saveName;
    }

    public int getMaxLineages() {
        return MAX_LINEAGES;
    }

    public int getMaxSets() {
        return MAX_SETS;
    }

    public int getMaxFeats() {
        return MAX_FEATS;
    }

    public int getMaxFightingStyles() {
        return MAX_FIGHTING_STYLES;
    }

    public int getMaxClasses() {
        return MAX_CLASSES;
    }

    public int getMaxWeaponMasteries() {
        return MAX_WEAPON_MASTERIES;
    }

    public ObservableItem getMainHand() {
        return mainHand;
    }

    public ObservableItem getOffHand() {
        return offHand;
    }

    public ObservableItem getArmor() {
        return armor;
    }

    public ObservableItem getShield() {
        return shield;
    }

    public ObservableInteger getAvailableFeats(int index) {
        return availableFeats[index];
    }

    public ObservableInteger getAvailableFightingStyles(int index) {
        return availableFightingStyles[index];
    }

    public ObservableInteger getMoney(int index) {
        return moneys[index];
    }

    public ObservableString getMoneyShown(int index) {
        return moneysShown[index];
    }

    public ObservableInteger getAbilityBase(int index) {
        return abilityBases[index];
    }

    public ObservableInteger getExhaustion() {
        return exhaustion;
    }

    public ObservableInteger getAvailableWeaponMasteries() {
        return availableWeaponMasteries;
    }

    public ObservableInteger getGenerationPoints() {
        return generationPoints;
    }

    public ObservableInteger getInitiativeBonus() {
        return initiativeBonus;
    }

    public ObservableInteger getProficiencyBonus() {
        return proficiencyBonus;
    }

    public ObservableInteger getSpeed() {
        return speed;
    }

    public ObservableInteger getDarkvision() {
        return darkvision;
    }

    public ObservableInteger getArmorClass() {
        return armorClass;
    }

    public ObservableInteger getPassivePerception() {
        return passivePerception;
    }

    public ObservableInteger getHealth() {
        return health;
    }

    public ObservableInteger getCustomizedHealth() {
        return customizedHealth;
    }

    public ObservableInteger getTemporaryHP() {
        return temporaryHP;
    }

    public ObservableInteger getCurrentHealth() {
        return currentHealth;
    }

    public ObservableInteger getCustomHealth() {
        return customHealth;
    }

    public ObservableInteger getCustomAC() {
        return customAC;
    }

    public ObservableInteger getFixedHealth() {
        return fixedHealth;
    }

    public ObservableInteger getHitDie(int index) {
        return hitDies[index];
    }

    public ObservableInteger[] getHitDies() {
        return hitDies;
    }

    public ObservableInteger getAvailableHitDie(int index) {
        return availableHitDies[index];
    }

    public ObservableInteger[] getAvailableHitDies() {
        return availableHitDies;
    }

    public ObservableInteger getMaximumHitDie(int index) {
        return maximumHitDies[index];
    }

    public ObservableInteger[] getMaximumHitDies() {
        return maximumHitDies;
    }

    public ObservableInteger getAbility(int index) {
        return abilities[index];
    }

    public ObservableInteger getAbilityModifier(int index) {
        return abilityModifiers[index];
    }

    public ObservableInteger getSavingThrowModifier(int index) {
        return savingThrowModifiers[index];
    }

    public ObservableInteger getSkillModifier(int index) {
        return skillModifiers[index];
    }

    public ObservableInteger getSpellSlot(int index) {
        return spellSlots[index];
    }

    public ObservableInteger getAvailableSpellSlot(int index) {
        return availableSpellSlots[index];
    }

    public ObservableInteger getMaxCantrips(int index) {
        return maxCantrips[index];
    }

    public ObservableInteger getMaxSpells(int index) {
        return maxSpells[index];
    }

    public ObservableBoolean isShortResting() {
        return shortResting;
    }

    public ObservableBoolean isLongResting() {
        return longResting;
    }

    public ObservableBoolean getBlinded() {
        return blinded;
    }

    public ObservableBoolean getHeroicInspiration() {
        return heroicInspiration;
    }

    public ObservableBoolean getCharmed() {
        return charmed;
    }

    public ObservableBoolean getDeafened() {
        return deafened;
    }

    public ObservableBoolean getFrightened() {
        return frightened;
    }

    public ObservableBoolean getGrappled() {
        return grappled;
    }

    public ObservableBoolean getIncapacitated() {
        return incapacitated;
    }

    public ObservableBoolean getIncapacitation() {
        return incapacitation;
    }

    public ObservableBoolean getInvisible() {
        return invisible;
    }

    public ObservableBoolean getParalyzed() {
        return paralyzed;
    }

    public ObservableBoolean getPetrified() {
        return petrified;
    }

    public ObservableBoolean getPoisoned() {
        return poisoned;
    }

    public ObservableBoolean getProne() {
        return prone;
    }

    public ObservableBoolean getProneness() {
        return proneness;
    }

    public ObservableBoolean getRestrained() {
        return restrained;
    }

    public ObservableBoolean getStunned() {
        return stunned;
    }

    public ObservableBoolean getUnconscious() {
        return unconscious;
    }

    public ObservableBoolean getAvailablePlusOne(int index) {
        return availablePlusOnes[index];
    }

    public ObservableBoolean getAvailablePlusTwo(int index) {
        return availablePlusTwos[index];
    }

    public ObservableBoolean getAvailablePlus(int index) {
        return availablePluses[index];
    }

    public ObservableBoolean getAvailableMinus(int index) {
        return availableMinuses[index];
    }

    public ObservableBoolean getAvailableSkill(int index) {
        return availableSkills[index];
    }

    public ObservableBoolean getAvailableExpertise(int index) {
        return availableExpertises[index];
    }

    public ObservableBoolean getAbilityPlusOne(int index) {
        return abilityPlusOnes[index];
    }

    public ObservableBoolean getAbilityPlusTwo(int index) {
        return abilityPlusTwos[index];
    }

    public ObservableBoolean getSavingThrowProficiency(int index) {
        return savingThrowProficiencies[index];
    }

    public ObservableBoolean getSkillProficiency(int index) {
        return skillProficiencies[index];
    }

    public ObservableBoolean getCustomSkill(int index) {
        return customSkills[index];
    }

    public ObservableBoolean getCustomExpertise(int index) {
        return customExpertises[index];
    }

    public ObservableBoolean getSkillExpertise(int index) {
        return skillExpertises[index];
    }

    public ObservableBoolean hasShieldProficiency() {
        return hasShieldProficiency;
    }

    public ObservableBoolean hasArmorProficiency() {
        return hasArmorProficiency;
    }

    public ObservableBoolean hasMainProficiency() {
        return hasMainProficiency;
    }

    public ObservableBoolean hasOffProficiency() {
        return hasOffProficiency;
    }

    public int[] getSkillAbilities() {
        return SKILL_ABILITIES;
    }

    public CustomObservableList<Trait> getTraits() {
        return traits;
    }

    public CustomObservableList<String> getWeaponProficiencies() {
        return weaponProficiencies;
    }

    public CustomObservableList<String> getArmorProficiencies() {
        return armorProficiencies;
    }

    public CustomObservableList<String> getToolProficiencies() {
        return toolProficiencies;
    }

    public CustomObservableList<String> getTotalToolProficiencies() {
        return totalToolProficiencies;
    }

    public ObservableString getClassEquipment(int index) {
        return classEquipment[index];
    }

    public ObservableString getBackgroundEquipment(int index) {
        return backgroundEquipment[index];
    }

    public ObservableString getWeaponMastery(int index) {
        return weaponMasteries[index];
    }

    public CustomObservableList<Proficiency> getChoiceToolProficiencies() {
        return choiceToolProficiencies;
    }

    public CustomObservableList<Proficiency> getSkillSources() {
        return skillSources;
    }

    public CustomObservableList<String> getSelectableAbilities() {
        return selectableAbilities;
    }

    public CustomObservableList<String> getSelectableFeats(int index) {
        return selectableFeats.getList().get(index);
    }

    public CustomObservableList<String> getSelectableFightingStyles(int index) {
        return selectableFightingStyles.getList().get(index);
    }

    public CustomObservableList<String> getSelectableSubclasses(int index) {
        return selectableSubclasses.getList().get(index);
    }

    public CustomObservableList<CustomObservableList<Spell>> getSelectableCantrips() {
        return selectableCantrips;
    }

    public CustomObservableList<CustomObservableList<Spell>> getSelectableSpells() {
        return selectableSpells;
    }

    public CustomObservableList<CustomObservableList<Spell>> getSpells() {
        return spells;
    }

    public CustomObservableList<CustomObservableList<Spell>> getCantrips() {
        return cantrips;
    }

    public CustomObservableList<Item> getItems() {
        return items;
    }

    // Binders
    private void bindSelectableSubclasses() {
        // Listen for changes to the 'classe' property and update selectableSubclasses
        // accordingly

        for (int classIndex = 0; classIndex < MAX_CLASSES; classIndex++) {
            int index = classIndex;

            selectableSubclasses.getList().add(new CustomObservableList<>());

            Runnable updateSubclasses = () -> {
                if (levels[index].get() >= 3) {
                    List<String> possibleSubclasses = new ArrayList<>(Arrays.asList(GROUPS.getStrings("classes", classes[index].get(), "subclasses")));
                    possibleSubclasses.add(RANDOM);
                    selectableSubclasses.getList().get(index).setAll(possibleSubclasses);
                } else {
                    // If level < 3, clear all subclasses
                    selectableSubclasses.getList().get(index).clear();
                }
            };

            classes[index].addListener(_ -> updateSubclasses.run());
            levels[index].addListener(_ -> updateSubclasses.run());

            // Initial population
            updateSubclasses.run();
        }
    }

    private boolean isClassSelectable(String classe) {
        // Check if the character meets the primary ability requirements for the class
        String[] primaryAbilities = GROUPS.getStrings("classes", classe, "primary_ability");

        if (primaryAbilities.length > 1) {
            // If the class has two primary abilities, check if the character needs to meet the requirements for both or either
            boolean both = GROUPS.getBoolean("classes", classe, "both_abilities");
            if (both) {
                for (String primaryAbility : primaryAbilities) {
                    if (abilities[getAbilityIndex(primaryAbility)].get() < 13) {
                        return false;
                    }
                }
            } else {
                for (String primaryAbility : primaryAbilities) {
                    if (abilities[getAbilityIndex(primaryAbility)].get() >= 13) {
                        return true;
                    }
                }
                return false;
            }
        } else if (primaryAbilities.length == 1 && abilities[getAbilityIndex(primaryAbilities[0])].get() < 13) {
            return false;
        }
        return true;
    }

    private void bindSelectableClasses() {
        Runnable updateselectableClasses = () -> {
            String[] totalClasses = GROUPS.getStrings("classes");
            List<String> remainingClasses = new ArrayList<>();
            remainingClasses.add(RANDOM);
            remainingClasses.addAll(Arrays.asList(totalClasses));

            for (ObservableString classe : classes) {
                if (!classe.get().equals(RANDOM)) {
                    remainingClasses.removeIf(c -> c.equals(classe.get()));
                }
            }
            mainClasses.setAll(remainingClasses);

            // Multiclassing can only be done if the first class meets the primary ability score requirements
            if (isClassSelectable(classes[0].get())) {
                List<String> removingClasses = new ArrayList<>();
                for (String classe : remainingClasses) {
                    if (!isClassSelectable(classe)) {
                        removingClasses.add(classe);
                    }
                }
                
                for (String classe : removingClasses) {
                    remainingClasses.removeIf(c -> c.equals(classe));
                }
            } else {
                remainingClasses = new ArrayList<>();
            }
            selectableClasses.setAll(remainingClasses);
        };
        for (ObservableString classe : classes) {
            classe.addListener(_ -> updateselectableClasses.run());
        }
        for (ObservableInteger ability : abilities) {
            ability.addListener(_ -> updateselectableClasses.run());
        }

        updateselectableClasses.run();
        com.dnd.content.CustomContent.addListener(updateselectableClasses); // new or deleted custom classes
    }

    private void bindOriginFeat() {
        background.addListener(
            (newVal) -> {
                originFeat.set(GROUPS.getString("backgrounds", newVal, "feat"));
                backgroundEquipment[0].set(newVal);
            });
    }

    private void bindselectableSizes() {
        species.addListener(
                (newVal) -> {
                    String[] sizes = GROUPS.getStrings("species", newVal, "size");
                    for (int i = 0; i < selectableSizes.length; i++) {
                        if (sizes != null && i < sizes.length) {
                            selectableSizes[i].set(sizes[i]);
                        } else {
                            selectableSizes[i].set("");
                        }
                    }
                    if (selectableSizes[1].get().equals("")) {
                        size.set(sizes != null && sizes.length > 0 ? sizes[0] : "");
                    } else if (sizes != null && !Arrays.asList(sizes).contains(size.get())) {
                        size.set(RANDOM);
                    }
                });

        // Initialize selectableSizes with empty strings
        for (int i = 0; i < selectableSizes.length; i++) {
            selectableSizes[i] = new ObservableString("");
        }
    }

    private void bindAvailableFeats() {
        for (int classIndex = 0; classIndex < feats.length; classIndex++) {
            int index = classIndex;
            Runnable updateAvailableFeats = () -> {
                int[] newFeats = GROUPS.getInts("classes", classes[index].get(), "feats");
                int i = 0;
                if (newFeats != null) {
                    for (int possibleFeat : newFeats) {
                        if (possibleFeat <= levels[index].get()) {
                            i++;
                        } else {
                            availableFeats[index].set(i);
                            return;
                        }
                    }
                }
                availableFeats[index].set(i);
            };

            classes[index].addListener(_ -> updateAvailableFeats.run());
            levels[index].addListener(_ -> updateAvailableFeats.run());

            availableFeats[index].addListener(
                (newVal) -> {
                    for (int i = newVal; i < feats[index].length; i++) {
                        feats[index][i].set(RANDOM);
                    }
                });
        }
    }

    private void bindFeatOnesTwos() {
        for (int i = 0; i < classes.length; i++) {
            int classIndex = i;
            for (int j = 0; j < feats[classIndex].length; j++) {
                int index = j;
                feats[classIndex][index].addListener(
                        (newVal) -> {
                            String[] abilitiesPossible = GROUPS.getStrings("feats", newVal, "abilities");
                            String randomValue = RANDOM;
                            if (abilitiesPossible.length == 1) {
                                randomValue = abilitiesPossible[0];
                            } else if (abilitiesPossible.length == 0) {
                                randomValue = NONE;
                            }
                            int n = GROUPS.getInt("feats", newVal, "max");
                            switch (n) {
                                case 2 -> {
                                    featTwos[classIndex][index].set(randomValue);
                                    featOnes[classIndex][index].set(randomValue);
                                }
                                case 1 -> {
                                    featTwos[classIndex][index].set(NONE);
                                    featOnes[classIndex][index].set(randomValue);
                                }
                                default -> {
                                    featTwos[classIndex][index].set(NONE);
                                    featOnes[classIndex][index].set(NONE);
                                }
                            }
                        });
            }
        }
    }

    private void bindselectableLineages() {
        species.addListener(
                (newVal) -> {
                    String[] lineages = GROUPS.getStrings("species", newVal, "lineages");
                    for (int i = 0; i < selectableLineages.length; i++) {
                        if (lineages != null && i < lineages.length) {
                            selectableLineages[i].set(lineages[i]);
                        } else {
                            selectableLineages[i].set("");
                        }
                    }
                });

        for (int i = 0; i < selectableLineages.length; i++) {
            selectableLineages[i] = new ObservableString("");
        }
    }

    private void bindGivenBonuses() {
        // Bind givenBonuses to track the total number of bonuses given
        Runnable updateGivenBonuses = () -> {
            int total = 0;
            for (ObservableBoolean plusOne : abilityPlusOnes) {
                if (plusOne.get()) {
                    total++;
                }
            }
            for (ObservableBoolean plusTwo : abilityPlusTwos) {
                if (plusTwo.get()) {
                    total += 2;
                }
            }
            givenBonuses.set(total);
        };
        for (ObservableBoolean plusOne : abilityPlusOnes) {
            plusOne.addListener(_ -> updateGivenBonuses.run());
        }
        for (ObservableBoolean plusTwo : abilityPlusTwos) {
            plusTwo.addListener(_ -> updateGivenBonuses.run());
        }
    }

    private void bindCreatureType() {
        species.addListener(
                (newVal) -> {
                    creatureType.set(GROUPS.getString("species", newVal, "type"));
                });
    }

    private void bindAvailablePlusOne(int index) {
        Runnable updateAvailablePlusOne = () -> {
            boolean bool = false;
            String[] possibleAbilities = GROUPS.getStrings("backgrounds", background.get(), "abilities");
            if (Arrays.asList(possibleAbilities).contains(ABILITY_NAMES[index])
                    && !abilityPlusTwos[index].get()
                    && (givenBonuses.get() < 3 || abilityPlusOnes[index].get())) {
                bool = true;
            }
            availablePlusOnes[index].set(bool); // set() ignores unchanged values
        };

        background.addListener(_ -> updateAvailablePlusOne.run());
        abilityPlusOnes[index].addListener(_ -> updateAvailablePlusOne.run());
        abilityPlusTwos[index].addListener(_ -> updateAvailablePlusOne.run());
        givenBonuses.addListener(_ -> updateAvailablePlusOne.run());

        availablePlusOnes[index].addListener(
                (newVal) -> {
                    if (!newVal && abilityPlusOnes[index].get()) {
                        abilityPlusOnes[index].set(false);
                    }
                });
    }

    private void bindAvailablePlusTwo(int index) {
        Runnable updateAvailablePlusTwo = () -> {
            boolean bool = false;
            String[] possibleAbilities = GROUPS.getStrings("backgrounds", background.get(), "abilities");
            if (Arrays.asList(possibleAbilities).contains(ABILITY_NAMES[index])
                    && !abilityPlusOnes[index].get()
                    && (givenBonuses.get() < 2 || abilityPlusTwos[index].get())) {
                bool = true;
            }
            availablePlusTwos[index].set(bool); // set() ignores unchanged values
        };

        background.addListener(_ -> updateAvailablePlusTwo.run());
        abilityPlusOnes[index].addListener(_ -> updateAvailablePlusTwo.run());
        abilityPlusTwos[index].addListener(_ -> updateAvailablePlusTwo.run());
        givenBonuses.addListener(_ -> updateAvailablePlusTwo.run());

        availablePlusTwos[index].addListener(
                (newVal) -> {
                    if (!newVal && abilityPlusTwos[index].get()) {
                        abilityPlusTwos[index].set(false);
                    }
                });
    }

    private void bindAvailablePluses(int index) {
        Runnable updateAvailablePluses = () -> {
            int value = abilityBases[index].get();
            int threshold = 1;
            if (value >= 13) {
                threshold = 2;
            }
            if (generationPoints.get() >= threshold && value < 15) {
                availablePluses[index].set(true);
            } else {
                availablePluses[index].set(false);
            }
        };
        generationPoints.addListener(_ -> updateAvailablePluses.run());
        abilityBases[index].addListener(_ -> updateAvailablePluses.run());
    }

    private void bindAvailableMinuses(int index) {
        Runnable updateAvailableMinuses = () -> {
            int value = abilityBases[index].get();
            int threshold = 1;
            if (value > 13) {
                threshold = 2;
            }
            if (generationPoints.get() + threshold <= 27 && value > 8) {
                availableMinuses[index].set(true);
            } else {
                availableMinuses[index].set(false);
            }
        };
        generationPoints.addListener(_ -> updateAvailableMinuses.run());
        abilityBases[index].addListener(_ -> updateAvailableMinuses.run());
    }

    private int tryAssign(int index, int iteration) {
        if (fixedSkills[index].get()) {
            return -1;
        }
        for (int i = 0; i < skillSources.size(); i++) {
            Proficiency skillSource = skillSources.getList().get(i);
            if ((skillSource.getName().equals(RANDOM)
                    && Arrays.asList(GROUPS.getStrings("classes", skillSource.getGroup(), "skills")).contains(SKILL_NAMES[index]))
                    || skillSource.getName().equals(SKILL_NAMES[index])) {
                return i;
            }
        }
        if (iteration < skillSources.size()) {
            Proficiency skillSource = skillSources.getList().get(iteration);
            int newIndex;
            if (!skillSource.getName().equals(RANDOM)) {
                // Does it recurse infinetely? Who knows, I hope not
                newIndex = tryAssign(getSkillIndex(skillSource.getName()), 0);
            } else {
                return tryAssign(index, iteration + 1);
            }
            if (newIndex >= 0 && newIndex != iteration) {
                skillSources.getList().get(newIndex).setName(skillSource.getName());
                skillSource.setName(RANDOM);
                return tryAssign(index, iteration + 1);
            } else {
                return tryAssign(index, iteration + 1);
            }
        } else {
            return -1;
        }
    }

    private boolean isSelectable(int index) {
        if (fixedSkills[index].get()) {
            // Unselectable if it's a fixed skill
            return false;
        } else {
            int selected = 0;
            for (int i = 0; i < skillProficiencies.length; i++) {
                if (skillProficiencies[i].get() && !fixedSkills[i].get()) {
                    selected++;
                }
            }
            if (skillProficiencies[index].get()) {
                selected--; // Don't count the currently selected skill, when we are at the limit we can still deselect it
            }
            // Unavailable if more selections than available
            if (selected >= skillSources.size()) {
                return false;
            }

            return tryAssign(index, 0) >= 0;
        }
    }

    private void bindSkills() {
        Runnable updateSkills = () -> {
            List<Proficiency> newSkills = new ArrayList<>();

            int skillNumber = GROUPS.getInt("classes", classes[0].get(), "skills_number");
            for (int i = 0; i < skillNumber; i++) {
                newSkills.add(new Proficiency(RANDOM, classes[0].get()));
            }
            for (int i = 1; i < classes.length; i++) {
                skillNumber = GROUPS.getInt("classes", classes[i].get(), "more_skills");
                for (int j = 0; j < skillNumber; j++) {
                    newSkills.add(new Proficiency(RANDOM, classes[i].get()));
                }
            }

            skillSources.setAll(newSkills);
        };
        updateSkills.run();

        for (ObservableString classe : classes) {
            classe.addListener(_ -> updateSkills.run());
        }

        Runnable updateSkill = () -> {
            for (int i = 0; i < skillProficiencies.length; i++) {
                if (!fixedSkills[i].get()) {
                    boolean selectable = isSelectable(i);
                    availableSkills[i].set(selectable);
                    if (!selectable) {
                        skillProficiencies[i].set(false);
                    }
                } else {
                    availableSkills[i].set(false);
                }
            }
        };

        for (int i = 0; i < skillProficiencies.length; i++) {
            final int index = i;
            skillProficiencies[index].addListener(_ -> {
                if (!fixedSkills[index].get()) {
                    if (skillProficiencies[index].get()) {
                        boolean alreadyAdded = false;
                        for (Proficiency skillSource : skillSources.getList()) {
                            if (skillSource.getName().equals(SKILL_NAMES[index])) {
                                alreadyAdded = true;
                                break;
                            }
                        }

                        if (!alreadyAdded) {
                            int newIndex = tryAssign(index, 0);
                            if (newIndex >= 0) {
                                skillSources.getList().get(newIndex).setName(SKILL_NAMES[index]);
                            }
                        }
                    } else {
                        for (Proficiency skillSource : skillSources.getList()) {
                            if (skillSource.getName().equals(SKILL_NAMES[index])) {
                                skillSource.setName(RANDOM);
                                break;
                            }
                        }
                    }
                    updateSkill.run();
                }
            });
        }
        skillSources.addListener(_ -> updateSkill.run());
        for (int i = 0; i < skillProficiencies.length; i++) {
            fixedSkills[i].addListener(_ -> updateSkill.run());
        }

        Runnable updateExpertise = () -> {
            for (int i = 0; i < skillExpertises.length; i++) {
                skillExpertises[i].set(fixedExpertises[i].get());
            }
        };
        for (int i = 0; i < skillExpertises.length; i++) {
            fixedExpertises[i].addListener(_ -> updateExpertise.run());
            skillProficiencies[i].addListener(_ -> updateExpertise.run());
        }
        updateExpertise.run();
    }

    private void bindFixedSkills() {
        Runnable updateFixedSkills = () -> {
            String[] possibleSkills = GROUPS.getStrings("backgrounds", background.get(), "skills");
            for (int i = 0; i < fixedSkills.length; i++) {
                fixedSkills[i].set(customSkills[i].get() || Arrays.asList(possibleSkills).contains(SKILL_NAMES[i]));
            }
        };
        background.addListener(_ -> updateFixedSkills.run());
        for (int i = 0; i < fixedSkills.length; i++) {
            customSkills[i].addListener(_ -> updateFixedSkills.run());
        }
        updateFixedSkills.run();
    }

    private void bindFixedExpertises() {
        for (int i = 0; i < fixedExpertises.length; i++) {
            final int index = i;
            Runnable updateFixedExpertise = () -> {
                fixedExpertises[index].set(customExpertises[index].get());
            };
            customExpertises[index].addListener(_ -> updateFixedExpertise.run());
            updateFixedExpertise.run();
        };
    }

    private void bindFinalAbility(int index) {
        // Bind finalAbilities to track (abilityBases + bonuses), defaulting to 10 if
        // abilityBases[index] is 0
        Runnable updateFinalAbility = () -> {
            int base = abilityBases[index].get(); // ObservableInteger
            int one = abilityPlusOnes[index].get() ? 1 : 0;
            int two = abilityPlusTwos[index].get() ? 2 : 0;
            int featOne = 0;
            int featTwo = 0;
            int boonOne = 0;
            int boonTwo = 0;

            for (int i = 0; i < classes.length; i++) {
                for (int j = 0; j < feats[i].length; j++) {
                    String featName = featOnes[i][j].get();
                    if (featName != null && featName.equals(ABILITY_NAMES[index])) {
                        if (GROUPS.getString("feats", feats[i][j].get(), "type").equals(EPIC_BOON)) {
                            boonOne++;
                        } else {
                            featOne++;
                        }
                    }

                    featName = featTwos[i][j].get();
                    if (featName != null && featName.equals(ABILITY_NAMES[index])) {
                        if (GROUPS.getString("feats", feats[i][j].get(), "type").equals(EPIC_BOON)) {
                            boonTwo++;
                        } else {
                            featTwo++;
                        }
                    }
                }
            }

            abilities[index].set(Math.min(
                    Math.min((base != 0 ? base : 10) + one + two + featOne + featTwo, 20) + boonOne + boonTwo, 30));
        };
        abilityBases[index].addListener(_ -> updateFinalAbility.run());
        abilityPlusOnes[index].addListener(_ -> updateFinalAbility.run());
        abilityPlusTwos[index].addListener(_ -> updateFinalAbility.run());

        for (int i = 0; i < classes.length; i++) {
            for (int j = 0; j < feats[i].length; j++) {
                featOnes[i][j].addListener(_ -> updateFinalAbility.run());
                featTwos[i][j].addListener(_ -> updateFinalAbility.run());
            }
        }
    }

    private void bindAbilityModifier(int index) {
        // Bind the abilityModifier to the corresponding ability
        Runnable updateAbilityModifier = () -> {
            int ability = abilities[index].get();
            int modifier = Math.floorDiv(ability - 10, 2);
            abilityModifiers[index].set(modifier);
        };
        abilities[index].addListener(_ -> updateAbilityModifier.run());
    }

    private void bindSavingThrowProficiencies(int index) {
        // Bind the savingThrowProficiencies to the corresponding ability
        Runnable updateSavingThrowProficiencies = () -> {
            String[] possibleSaves = GROUPS.getStrings("classes", classes[0].get(), "abilities");
            savingThrowProficiencies[index].set(Arrays.asList(possibleSaves).contains(ABILITY_NAMES[index]));
        };
        classes[0].addListener(_ -> updateSavingThrowProficiencies.run());
    }

    private void bindSavingThrowBonus(int index) {
        // The proficiency bonus applies only to proficient saving throws
        Runnable updateSavingThrowBonus = () ->
            savingThrowBonuses[index].set(savingThrowProficiencies[index].get() ? proficiencyBonus.get() : 0);
        savingThrowProficiencies[index].addListener(_ -> updateSavingThrowBonus.run());
        proficiencyBonus.addListener(_ -> updateSavingThrowBonus.run());
    }

    private void bindGenerationPoints() {
        Runnable updateGenerationPoints = () -> {
            int points = 27;
            if (generationMethod.get().equals("POINT_BUY")) {
                for (ObservableInteger abilityBase : abilityBases) {
                    int value = abilityBase.get();
                    if (value > 8) {
                        int upTo13 = Math.min(value, 13) - 8;
                        int above13 = Math.max(0, value - 13);
                        points -= upTo13 * 1 + above13 * 2;
                    }
                }
            }
            generationPoints.set(points);
        };

        generationMethod.addListener(_ -> updateGenerationPoints.run());
        for (ObservableInteger abilityBase : abilityBases) {
            abilityBase.addListener(_ -> updateGenerationPoints.run());
        }
    }

    private void bindGenerationMethod() {
        generationMethod.addListener(
                (newVal) -> {
                    if (newVal.equals("STANDARD_ARRAY") || newVal.equals(RANDOM)) {
                        for (ObservableString abilityBaseShown : abilityBasesShown) {
                            abilityBaseShown.set(RANDOM);
                        }
                    } else if (newVal.equals("POINT_BUY")) {
                        // reset all abilities to 8
                        for (ObservableInteger abilityBase : abilityBases) {
                            abilityBase.set(8);
                        }
                    }
                });
    }

    private void bindSavingThrowModifier(int index) {
        // Bind the abilityModifier to the corresponding ability
        Runnable updateSavingThrowModifier = () -> {
            savingThrowModifiers[index].set(
                abilityModifiers[index].get() + savingThrowBonuses[index].get()
            );
        };
        abilityModifiers[index].addListener(_ -> updateSavingThrowModifier.run());
        savingThrowBonuses[index].addListener(_ -> updateSavingThrowModifier.run());
    }

    private void bindSkillModifier(int index) {
        // Bind the skillModifier to the corresponding ability
        Runnable updateSkillModifier = () -> {
            int prof = 1;
            if (skillExpertises[index].get()) {
                prof = 2;
            }
            skillModifiers[index].set(
                abilityModifiers[SKILL_ABILITIES[index]].get() + skillBonuses[index].get() * prof
            );
        };
        abilityModifiers[SKILL_ABILITIES[index]].addListener(_ -> updateSkillModifier.run());
        skillBonuses[index].addListener(_ -> updateSkillModifier.run());
        skillExpertises[index].addListener(_ -> updateSkillModifier.run());
    }

    private void bindSkillBonus(int index) {
        Runnable updateSkillBonus = () ->
            skillBonuses[index].set(skillProficiencies[index].get() ? proficiencyBonus.get() : 0);
        skillProficiencies[index].addListener(_ -> updateSkillBonus.run());
        proficiencyBonus.addListener(_ -> updateSkillBonus.run());
    }

    private void bindSkillProficiency(int index) {
        // Bind the skillModifier to the corresponding ability
        skillProficiencies[index] = new ObservableBoolean(false);

        fixedSkills[index].addListener(
            (newVal) -> {
                if (newVal || !availableSkills[index].get()) {
                    skillProficiencies[index].set(newVal);
                }
            });
    }

    private void bindSpeed() {
        Runnable updateSpeed = () -> {
            if (grappled.get() || paralyzed.get() || petrified.get() || restrained.get() || unconscious.get()) {
                speed.set(0);
                return;
            }
            int baseSpeed = GROUPS.getInt("species", species.get(), "speed");
            if (baseSpeed <= 0) {
                baseSpeed = 30;
            }
            int armorMalus = abilities[STR].get() < armor.get().getStrength() ? 10 : 0;
            speed.set(Math.max(baseSpeed - exhaustion.get() * 5 - armorMalus, 0));
        };
        species.addListener(_ -> updateSpeed.run());
        lineage.addListener(_ -> updateSpeed.run());
        exhaustion.addListener(_ -> updateSpeed.run());
        grappled.addListener(_ -> updateSpeed.run());
        paralyzed.addListener(_ -> updateSpeed.run());
        petrified.addListener(_ -> updateSpeed.run());
        restrained.addListener(_ -> updateSpeed.run());
        unconscious.addListener(_ -> updateSpeed.run());
        abilities[STR].addListener(_ -> updateSpeed.run());
        armor.addListener(_ -> updateSpeed.run());
    }

    private void bindDarkvision() {
        Runnable updateDarkvision = () -> {
            int baseDarkvision = GROUPS.getInt("species", species.get(), "darkvision");
            darkvision.set(baseDarkvision);
        };
        species.addListener(_ -> updateDarkvision.run());
        lineage.addListener(_ -> updateDarkvision.run());
    }

    private void bindArmorClass() {
        Runnable updateArmorClass = () -> {
            int base = armor.get().getArmorClass();
            int dexterity = armor.get().getDexterity();
            int shieldAC = 0;
            if (hasShieldProficiency.get()) {
                shieldAC = shield.get().getArmorClass(); // If shield is equipped and has proficiency, add its AC
            }
            // items.json "dexterity": -1 = full DEX bonus, 0 = none, N > 0 = at most +N. No armor: full bonus.
            int dexModifier = abilityModifiers[DEX].get();
            int modifier;
            if (!armor.get().getType().equals("ARMOR")) {
                modifier = dexModifier;
            } else {
                modifier = switch (dexterity) {
                    case -1 -> dexModifier;
                    case 0 -> 0;
                    default -> Math.min(dexModifier, dexterity);
                };
            }
            if (customAC.get() > 0) {
                armorClass.set(customAC.get());
            } else {
                armorClass.set(Math.max(base, 10) + modifier + shieldAC);
            }
        };
        abilityModifiers[DEX].addListener(_ -> updateArmorClass.run());
        armorProficiencies.addListener(_ -> updateArmorClass.run());
        hasShieldProficiency.addListener(_ -> updateArmorClass.run());
        customAC.addListener(_ -> updateArmorClass.run());
        armor.addListener(_ -> updateArmorClass.run());
        shield.addListener(_ -> updateArmorClass.run());
    }

    private void bindPassivePerception() {
        Runnable updatePassivePerception = () -> {
            passivePerception.set(10 + skillModifiers[getSkillIndex("PERCEPTION")].get());
        };
        skillModifiers[getSkillIndex("PERCEPTION")].addListener(_ -> updatePassivePerception.run());
    }

    private void bindLanguages() {
        Runnable updateLanguages = () -> {
            String[] commonLanguages = GROUPS.getStrings("common_languages");
            List<String> languagesList = new ArrayList<>();
            languagesList.addAll(Arrays.asList(commonLanguages));

            if (languagesList.contains(languageOne.get())) {
                languagesList.remove(languageOne.get());
            }
            if (languagesList.contains(languageTwo.get())) {
                languagesList.remove(languageTwo.get());
            }
            languagesList.add(RANDOM);
            selectableLanguages.setAll(languagesList);
        };

        languageOne.addListener(_ -> updateLanguages.run());
        languageTwo.addListener(_ -> updateLanguages.run());
        updateLanguages.run();
    }

    private void bindProficiencyBonus() {
        Runnable updateProficiencyBonus = () -> {
            int total = 0;
            for (ObservableInteger level : levels) {
                total += level.get();
            }
            totalLevel.set(total);
            proficiencyBonus.set((total + 7) / 4);
        };
        for (int i = 0; i < classes.length; i++) {
            levels[i].addListener(_ -> updateProficiencyBonus.run());
        }
    }

    private void bindInitiativeBonus() {
        Runnable updateInitiativeBonus = () -> {
            initiativeBonus.set(
                    abilityModifiers[DEX].get());
        };
        abilityModifiers[DEX].addListener(_ -> updateInitiativeBonus.run());
    }

    private void bindHealth() {
        Runnable updateHealth = () -> {
            int oldHealth = health.get();
            int fix = hitDies[0].get() + abilityModifiers[CON].get();
            int var = 0;
            int[] newMaximumHitDies = { 0, 0, 0, 0 };

            for (int i = 0; i < classes.length; i++) {
                int isFirstClass = 0;
                if (i == 0) {
                    isFirstClass = 1;
                }
                fix += Math.max((levels[i].get() - isFirstClass) * abilityModifiers[CON].get(), 0);
                if (healthMethod.get().equals("MEDIUM_HP")) {
                    var += Math.max((levels[i].get() - isFirstClass) * (hitDies[i].get() / 2 + 1), 0);
                }

                switch (hitDies[i].get()) {
                    case 6 -> newMaximumHitDies[0] += levels[i].get();
                    case 8 -> newMaximumHitDies[1] += levels[i].get();
                    case 10 -> newMaximumHitDies[2] += levels[i].get();
                    case 12 -> newMaximumHitDies[3] += levels[i].get();
                }
            }

            if (healthMethod.get().equals(CUSTOM)) {
                var = customizedHealth.get();
            }

            for (int i = 0; i < 4; i++) {
                if (newMaximumHitDies[i] > maximumHitDies[i].get()) {
                    availableHitDies[i].set(
                            availableHitDies[i].get() + (newMaximumHitDies[i] - maximumHitDies[i].get()));
                } else if (availableHitDies[i].get() > newMaximumHitDies[i]) {
                    availableHitDies[i].set(newMaximumHitDies[i]);
                }

                maximumHitDies[i].set(newMaximumHitDies[i]);
            }

            fixedHealth.set(Math.max(fix, 1));
            health.set(Math.max(fixedHealth.get() + var + customHealth.get(), 1));

            if (health.get() > oldHealth) {
                currentHealth.set(currentHealth.get() + (health.get() - oldHealth));
            }
        };

        for (int i = 0; i < classes.length; i++) {
            levels[i].addListener(_ -> updateHealth.run());
            hitDies[i].addListener(_ -> updateHealth.run());
        }
        healthMethod.addListener(_ -> updateHealth.run());
        customizedHealth.addListener(_ -> updateHealth.run());
        abilityModifiers[CON].addListener(_ -> updateHealth.run());

        Runnable maxHealth = () -> {
            if (currentHealth.get() > health.get()) {
                currentHealth.set(health.get());
            }
        };
        health.addListener(_ -> maxHealth.run());
        currentHealth.addListener(_ -> maxHealth.run());

        currentHealthShown.addListener(v -> currentHealth.set(Numbers.parseIntOr(v, health.get())));

        currentHealth.addListener((newValue) -> {
            if (newValue != null) {
                currentHealthShown.set(String.valueOf(newValue));
            }
        });

        customHealthShown.addListener(v -> customHealth.set(Numbers.parseIntOr(v, 0)));

        customHealth.addListener((newValue) -> {
            if (newValue != null) {
                customHealthShown.set(String.valueOf(newValue));
            }
        });

        customACShown.addListener(v -> customAC.set(Numbers.parseIntOr(v, 0)));

        customAC.addListener((newValue) -> {
            if (newValue != null) {
                customACShown.set(String.valueOf(newValue));
            }
        });

        temporaryHPShown.addListener(v -> temporaryHP.set(Numbers.parseIntOr(v, 0)));

        temporaryHP.addListener((newValue) -> {
            if (newValue != null) {
                temporaryHPShown.set(String.valueOf(newValue));
            }
        });
    }

    private void bindHitDie() {
        for (int i = 0; i < classes.length; i++) {
            int index = i;
            Runnable updateHitDie = () -> {
                int baseHitDie = GROUPS.getInt("classes", classes[index].get(), "hit_die");
                hitDies[index].set(baseHitDie > 0 ? baseHitDie : 4);
            };
            classes[index].addListener(_ -> updateHitDie.run());
        }
    }

    private void bindMoneys() {
        for (int i = 0; i < moneys.length; i++) {
            int index = i;
            moneysShown[index].addListener(v -> moneys[index].set(Numbers.parseIntOr(v, 0)));

            moneys[index].addListener((newValue) -> {
                if (newValue != null) {
                    moneysShown[index].set(String.valueOf(newValue));
                }
            });
        }
    }

    private void bindWeaponMasteries() {
        Runnable updateAvailableWeaponMasteries = () -> {
            int totalMasteries = 0;
            for (int i = 0; i < classes.length; i++) {
                int[] possibleWeaponMasteries = GROUPS.getInts("classes", classes[i].get(), "masteries");
                if (possibleWeaponMasteries.length > 0 && levels[i].get() > 0) {
                    totalMasteries += possibleWeaponMasteries[levels[i].get() - 1];
                }
            }
            totalMasteries = Math.min(totalMasteries, selectableWeaponMasteries.size() - 1);

            availableWeaponMasteries.set(totalMasteries);
        };
        for (int i = 0; i < classes.length; i++) {
            levels[i].addListener(_ -> updateAvailableWeaponMasteries.run());
            classes[i].addListener(_ -> updateAvailableWeaponMasteries.run());
        }
        selectableWeaponMasteries.addListener(_ -> updateAvailableWeaponMasteries.run());

        Runnable updateWeaponMasteries = () -> {
            for (int i = 0; i < MAX_WEAPON_MASTERIES; i++) {
                if (availableWeaponMasteries.get() <= i && !weaponMasteries[i].get().equals(RANDOM)) {
                    weaponMasteries[i].set(RANDOM);
                }
            }
        };
        availableWeaponMasteries.addListener(_ -> updateWeaponMasteries.run());

        Runnable updateSelectableWeaponMasteries = () -> {
            String[] weapons = ITEMS.getAllWeapons();
            List<String> newMasteries = new ArrayList<>();
            for (String weapon : weapons) {
                for (String prof : weaponProficiencies.getList()) {
                    String tag = GROUPS.getString("weapon categories", prof, "tag");
                    String[] attributes = GROUPS.getStrings("weapon categories", prof, "attributes");
                    if (Arrays.asList(ITEMS.getStrings(weapon, "tags")).contains(tag)) {
                        boolean hasAttributes = true;
                        for (String attribute : attributes) {
                            hasAttributes = false;
                            if (Arrays.asList(ITEMS.getStrings(weapon, "properties")).contains(attribute)) {
                                hasAttributes = true;
                                break;
                            }
                        }
                        if (hasAttributes) {
                            newMasteries.add(weapon);
                            break;
                        }
                    }
                }
            }


            for (ObservableString weaponMastery : weaponMasteries) {
                if (newMasteries.contains(weaponMastery.get())) {
                    newMasteries.remove(weaponMastery.get());
                }
            }

            newMasteries.add(RANDOM);
            selectableWeaponMasteries.setAll(newMasteries);
        };
        for (ObservableString weaponMastery : weaponMasteries) {
            weaponMastery.addListener(_ -> updateSelectableWeaponMasteries.run());
        }
        weaponProficiencies.addListener(_ -> updateSelectableWeaponMasteries.run());
        updateSelectableWeaponMasteries.run();
    }

    private void bindLevel() {
        for (int i = 0; i < classes.length; i++) {
            int index = i;
            // RANDOM (or anything that isn't a number) means level 0
            levelsShown[index].addListener(v -> levels[index].set(Numbers.parseIntOr(v, 0)));

            // Update `levelShown` when `level` changes
            levels[index].addListener((newValue) -> {
                if (newValue != null) {
                    if (newValue == 0) {
                        // If level is 0, set `levelShown` to RANDOM
                        levelsShown[index].set(RANDOM);
                    } else {
                        // Otherwise, set `levelShown` to the string representation of the level
                        levelsShown[index].set(String.valueOf(newValue));
                    }
                }
            });
        }
    }

    private void bindAbilityBase(int index) {
        Runnable bindSelectableAbilities = () -> {
            List<String> standardList = new ArrayList<>();
            for (int standard : STANDARD_ARRAY) {
                standardList.add(String.valueOf(standard));
            }
            for (ObservableString abilityBase : abilityBasesShown) {
                if (standardList.contains(abilityBase.get())) {
                    standardList.remove(abilityBase.get());
                }
            }
            standardList.add(RANDOM);
            selectableAbilities.setAll(standardList);
        };
        bindSelectableAbilities.run();

        abilityBasesShown[index].addListener((newValue) -> {
            // RANDOM, empty or not a number means "no base score yet"
            abilityBases[index].set(Numbers.parseIntOr(newValue, 0));
            bindSelectableAbilities.run();
        });

        abilityBases[index].addListener((newValue) -> {
            if (newValue != null) {
                if (newValue == 0) {
                    abilityBasesShown[index].set(RANDOM);
                } else {
                    abilityBasesShown[index].set(String.valueOf(newValue));
                }
            }
        });
    }

    private void bindTraits() {
        Runnable updateTraits = () -> {
            List<Trait> newTraits = new ArrayList<>();
            String[] traitNames = GROUPS.getStrings("species", species.get(), "traits");
            if (traitNames != null) {
                for (String trait : traitNames) {
                    newTraits.add(new Trait(this, trait));
                }
            }

            traitNames = GROUPS.getStrings("species", species.get(), "lineages", lineage.get(), "traits");
            if (traitNames != null) {
                for (String trait : traitNames) {
                    newTraits.add(new Trait(this, trait));
                }
            }

            traitNames = GROUPS.getStrings("feats", originFeat.get(), "traits");
            if (traitNames != null) {
                for (String trait : traitNames) {
                    newTraits.add(new Trait(this, trait));
                }
            }

            boolean alreadyAdded;
            for (int i = 0; i < classes.length; i++) {
                traitNames = GROUPS.getStrings("classes", classes[i].get(), "traits");
                if (traitNames != null) {
                    for (String trait : traitNames) {
                        if (levels[i].get() >= GROUPS.getInt("classes", classes[i].get(), "traits", trait )) {
                            alreadyAdded = false;
                            for (Trait newTrait : newTraits) {
                                if (newTrait.getName().equals(trait)) {
                                    alreadyAdded = true;
                                    break;
                                }
                            }
                            if (!alreadyAdded) {
                                newTraits.add(new Trait(this, trait, levels[i]));
                            }
                        }
                    }
                }

                traitNames = GROUPS.getStrings("classes", classes[i].get(), "subclasses", subclasses[i].get(), "traits");
                if (traitNames != null) {
                    for (String trait : traitNames) {
                        if (levels[i].get() >= GROUPS.getInt("classes", classes[i].get(), "subclasses",subclasses[i].get(), "traits", trait)) {
                            alreadyAdded = false;
                            for (Trait newTrait : newTraits) {
                                if (newTrait.getName().equals(trait)) {
                                    alreadyAdded = true;
                                    break;
                                }
                            }
                            if (!alreadyAdded) {
                                newTraits.add(new Trait(this, trait, levels[i]));
                            }
                        }
                    }
                }

                for (ObservableString feat : feats[i]) {
                    if (possibleFeats.getList().get(i).getList().contains(feat.get())) {
                        traitNames = GROUPS.getStrings("feats", feat.get(), "traits");
                        if (traitNames != null) {
                            for (String trait : traitNames) {
                                alreadyAdded = false;
                                for (Trait newTrait : newTraits) {
                                    if (newTrait.getName().equals(trait)) {
                                        alreadyAdded = true;
                                        break;
                                    }
                                }
                                if (!alreadyAdded) {
                                    newTraits.add(new Trait(this, trait, levels[i]));
                                }
                            }
                        }
                    }
                }

                for (ObservableString fightingStyle : fightingStyles[i]) {
                    if (!fightingStyle.get().equals(RANDOM)) {
                        newTraits.add(new Trait(this, fightingStyle.get(), levels[i]));
                    }
                }
            }

            // Keep existing traits (and their remaining charges); dispose of everything not kept,
            // so dropped traits stop listening to the character
            List<Trait> result = new ArrayList<>();
            for (Trait candidate : newTraits) {
                Trait existing = traits.getList().stream()
                    .filter(trait -> trait.isSameAs(candidate))
                    .findFirst()
                    .orElse(null);
                if (existing != null && result.stream().noneMatch(trait -> trait == existing)) {
                    candidate.dispose();
                    result.add(existing);
                } else {
                    result.add(candidate);
                }
            }
            for (Trait old : traits.getList()) {
                if (result.stream().noneMatch(trait -> trait == old)) {
                    old.dispose();
                }
            }

            traits.setAll(result);
        };

        species.addListener(_ -> updateTraits.run());
        lineage.addListener(_ -> updateTraits.run());
        originFeat.addListener(_ -> updateTraits.run());
        for (int i = 0; i < classes.length; i++) {
            levels[i].addListener(_ -> updateTraits.run());
            for (ObservableString feat : feats[i]) {
                feat.addListener(_ -> updateTraits.run());
            }
            for (ObservableString fightingStyle : fightingStyles[i]) {
                fightingStyle.addListener(_ -> updateTraits.run());
            }
            classes[i].addListener(_ -> updateTraits.run());
            subclasses[i].addListener(_ -> updateTraits.run());
        }
        updateTraits.run();
    }

    private void bindFeatsAbilities() {
        for (int i = 0; i < classes.length; i++) {
            int classIndex = i;
            for (int j = 0; j < feats[classIndex].length; j++) {
                int index = j;
                Runnable updateFeatAbilities = () -> {
                    String[] featAbilities = GROUPS.getStrings("feats", feats[classIndex][index].get(), "abilities");
                    for (int k = 0; k < featsAbilities[classIndex][index].length; k++) {
                        if (k < featAbilities.length) {
                            featsAbilities[classIndex][index][k].set(featAbilities[k]);
                        } else {
                            featsAbilities[classIndex][index][k].set("");
                        }
                    }
                };
                feats[classIndex][index].addListener(_ -> updateFeatAbilities.run());
                updateFeatAbilities.run();
            }
        }
    }

    private void bindWeaponProficiencies() {
        Runnable updateWeaponProficiencies = () ->
            weaponProficiencies.setAll(collectFromClasses("weapons", "extra_weapons"));
        updateWeaponProficiencies.run();
        for (ObservableString classe : classes) {
            classe.addListener(_ -> updateWeaponProficiencies.run());
        }
    }

    private void bindArmorProficiencies() {
        Runnable updateArmorProficiencies = () ->
            armorProficiencies.setAll(collectFromClasses("armors", "extra_armors"));
        updateArmorProficiencies.run();
        for (ObservableString classe : classes) {
            classe.addListener(_ -> updateArmorProficiencies.run());
        }
    }

    /** Values of firstClassKey for the first class and otherClassKey for the others, without duplicates. */
    private List<String> collectFromClasses(String firstClassKey, String otherClassKey) {
        Set<String> result = new LinkedHashSet<>();
        for (int i = 0; i < classes.length; i++) {
            String key = (i == 0) ? firstClassKey : otherClassKey;
            for (String value : GROUPS.getStrings("classes", classes[i].get(), key)) {
                if (value != null) {
                    result.add(value);
                }
            }
        }
        return new ArrayList<>(result);
    }

    private void bindToolProficiencies() {
        Runnable updateToolProficiencies = () -> {
            List<String> takenTools = new ArrayList<>();
            List<String> newTools = new ArrayList<>();
            // in the 2024 rules only one tool proficiency is given for each background.
            // Done like this for future compatibility
            String tool = GROUPS.getString("backgrounds", background.get(), "tool");
            if (tool.isEmpty()) {
                tool = null; // background without a tool
            }
            if (tool != null && !takenTools.contains(tool)) {
                newTools.add(tool);
                takenTools.add(tool);
            } else if (tool != null && SETS.contains(tool)) {
                newTools.add(tool);
            }

            for (int i = 0; i < classes.length; i++) {
                String category = "extra_tools";
                if (i == 0) {
                    category = "tools";
                }
                String[] tools = GROUPS.getStrings("classes", classes[i].get(), category);
                if (tools != null) {
                    for (String classTool : tools) {
                        if (classTool != null && !takenTools.contains(classTool)) {
                            newTools.add(classTool);
                            takenTools.add(classTool);
                        } else if (classTool != null && SETS.contains(classTool)) {
                            newTools.add(classTool);
                        }
                    }
                }
            }

            toolProficiencies.setAll(newTools); // Only triggers listeners once
        };

        background.addListener(_ -> updateToolProficiencies.run());
        for (ObservableString classe : classes) {
            classe.addListener(_ -> updateToolProficiencies.run());
        }
        updateToolProficiencies.run();
    }

    private void bindIncapacitated() {
        Runnable updateIncapacitated = () -> {
            if (paralyzed.get() || petrified.get() || stunned.get() || unconscious.get()) {
                incapacitation.set(true);
            } else {
                incapacitation.set(false);
            }
        };
        paralyzed.addListener(_ -> updateIncapacitated.run());
        petrified.addListener(_ -> updateIncapacitated.run());
        stunned.addListener(_ -> updateIncapacitated.run());
        unconscious.addListener(_ -> updateIncapacitated.run());
    }

    private void bindProne() {
        Runnable updateProne = () -> {
            if (unconscious.get()) {
                prone.set(true);
                proneness.set(true);
            } else {
                proneness.set(false);
            }
        };
        unconscious.addListener(_ -> updateProne.run());
    }

    private void bindFightingStyles() {
        for (int classIndex = 0; classIndex < classes.length; classIndex++) {
            int index = classIndex;
            
            Runnable updateAvailableFightingStyles = () -> {
                int[] newFightingStyles = GROUPS.getInts("classes", classes[index].get(), "fighting_styles");
                int i = 0;
                for (int fightingStyle : newFightingStyles) {
                    if (fightingStyle <= levels[index].get()) {
                        i++;
                    }
                }
                newFightingStyles = GROUPS.getInts("classes", classes[index].get(), "subclasses", subclasses[index].get(), "fighting_styles");
                for (int fightingStyle : newFightingStyles) {
                    if (fightingStyle <= levels[index].get()) {
                        i++;
                    }
                }

                availableFightingStyles[index].set(i);
            };

            classes[index].addListener(_ -> updateAvailableFightingStyles.run());
            subclasses[index].addListener(_ -> updateAvailableFightingStyles.run());
            levels[index].addListener(_ -> updateAvailableFightingStyles.run());

            availableFightingStyles[index].addListener(
                (newVal) -> {
                    for (int i = newVal; i < fightingStyles[index].length; i++) {
                        fightingStyles[index][i].set(RANDOM);
                    }
                });

            selectableFightingStyles.getList().add(new CustomObservableList<>());
            Runnable updateSelectableFightingStyles = () -> {
                List<String> newFightingStyles = new ArrayList<>(Arrays.asList(GROUPS.getStrings("fighting_styles")));
                for (int i = 0; i < classes.length; i++) {
                    for (ObservableString fightingStyle : fightingStyles[i]) {
                        if (newFightingStyles.contains(fightingStyle.get())) {
                            newFightingStyles.remove(fightingStyle.get());
                        }
                    }
                }
                List<String> removeFightingStyles = new ArrayList<>();
                for (String fightingStyle : newFightingStyles) {
                    String[] fightingClasses = GROUPS.getStrings("fighting_styles", fightingStyle, "classes");
                    if (fightingClasses.length > 0 && !Arrays.asList(fightingClasses).contains(classes[index].get())) {
                        removeFightingStyles.add(fightingStyle);
                    }
                }
                newFightingStyles.removeAll(removeFightingStyles);
                newFightingStyles.add(RANDOM);

                selectableFightingStyles.getList().get(index).setAll(newFightingStyles);
            };

            for (int i = 0; i < classes.length; i++) {
                for (ObservableString fightingStyle : fightingStyles[i]) {
                    fightingStyle.addListener(_ -> updateSelectableFightingStyles.run());
                }
            }
            updateSelectableFightingStyles.run();
        }
    }

    private void bindSelectableFeats() {
        for (int classIndex = 0; classIndex < classes.length; classIndex++) {
            possibleFeats.getList().add(new CustomObservableList<>());
            selectableFeats.getList().add(new CustomObservableList<>());
            int index = classIndex;
            Runnable updateSelectableFeats = () -> {
                List<String> newFeats = new ArrayList<>();

                String[] selectableFeatsTotal = GROUPS.getSelectableFeats();
                for (String feat : selectableFeatsTotal) {
                    int[] stats = GROUPS.getInts("feats", feat, "stats");
                    boolean magic = GROUPS.getBoolean("feats", feat, "magic");
                    String[] proficienciesArmor = GROUPS.getStrings("feats", feat, "armorProficiencies");
                    String type = GROUPS.getString("feats", feat, "type");
                    boolean valid = true;

                    boolean found;
                    for (String proficiency : proficienciesArmor) {
                        found = false;
                        for (String obsStr : armorProficiencies.getList()) {
                            if (obsStr != null && proficiency.equals(obsStr)) {
                                found = true;
                                break;
                            }
                        }
                        if (!found) {
                            valid = false;
                        }
                    }

                    found = true;

                    for (int i = 0; i < stats.length && valid; i++) {
                        if (stats[i] > 0) {
                            found = false;
                            if (abilities[i].get() >= stats[i]) {
                                found = true;
                                break;
                            }
                        }
                    }

                    if (!found) {
                        valid = false;
                    }

                    if (magic && (GROUPS.getInt("classes", classes[index].get(), "spell_levels") == 0 && GROUPS.getInt("classes", classes[index].get(), "subclasses", subclasses[index].get(), "spell_levels") == 0)) {
                        valid = false;
                    }

                    boolean epicBoon = false;
                    for (ObservableString actualFeat : feats[index]) {
                        if (GROUPS.getString("feats", actualFeat.get(), "type").equals(EPIC_BOON)
                                && !actualFeat.get().equals(feat)) {
                            epicBoon = true;
                            break;
                        }
                    }

                    if (!feat.equals(originFeat.get())
                            && (valid || type.equals("ORIGIN"))
                            && levels[index].get() >= GROUPS.getInt("feats", feat, "level")
                            && (!type.equals(EPIC_BOON) || !epicBoon)) {
                        newFeats.add(feat);
                    }
                }
                possibleFeats.getList().get(index).setAll(newFeats);

                // Avoid duplicate non repeatable feats
                List<String> removeFeats = new ArrayList<>();
                for (String newFeat : newFeats) {
                    for (int i = 0; i < classes.length; i++) {
                        for (ObservableString feat : feats[i]) {
                            if (newFeat.equals(feat.get())
                                    && !GROUPS.getBoolean("feats", feat.get(), "repeatable")) {
                                removeFeats.add(newFeat);
                            }
                        }
                    }

                    if (originFeat.get().equals(newFeat)
                            && !GROUPS.getBoolean("feats", newFeat, "repeatable")) {
                        removeFeats.add(newFeat);
                    }
                }
                newFeats.removeAll(removeFeats);

                newFeats.add(RANDOM);
                selectableFeats.getList().get(index).setAll(newFeats);
            };

            originFeat.addListener(_ -> updateSelectableFeats.run());
            levels[index].addListener(_ -> updateSelectableFeats.run());
            classes[index].addListener(_ -> updateSelectableFeats.run());
            for (ObservableInteger ability : abilities) {
                ability.addListener(_ -> updateSelectableFeats.run());
            }
            for (ObservableString feat : feats[index]) {
                feat.addListener(_ -> updateSelectableFeats.run());
            }
            updateSelectableFeats.run();
        }
    }

    private void bindClassEquipment() {
        classes[0].addListener((newVal) -> {
            classEquipment[0].set(newVal);

            String[] equipments = GROUPS.getStrings("classes", newVal, "equipment");

            for (int i = 1; i < classEquipment.length; i++) {
                if (i - 1 < equipments.length) {
                    classEquipment[i].set(RANDOM);
                } else {
                    classEquipment[i].set("");
                }
            }
        });
    }

    private void bindBackgroundEquipment() {
        background.addListener((newVal) -> {
            backgroundEquipment[0].set(newVal);

            String[] equipments = GROUPS.getStrings("backgrounds", newVal, "equipment");

            for (int i = 1; i < backgroundEquipment.length; i++) {
                if (i - 1 < equipments.length) {
                    backgroundEquipment[i].set(RANDOM);
                } else {
                    backgroundEquipment[i].set("");
                }
            }
        });
    }

    private void bindChoiceToolProficiencies() {
        Runnable updateProficiencies = () -> {
            List<String> newTools = new ArrayList<>();
            for (String equipment : toolProficiencies.getList()) {
                if (!SETS.contains(equipment)) {
                    newTools.add(equipment);
                }
            }
            for (Proficiency choice : choiceToolProficiencies.getList()) {
                if (!choice.getName().equals(RANDOM)) {
                    newTools.add(choice.getName());
                }
            }
            totalToolProficiencies.setAll(newTools);
        };

        // One listener per current choice: drop the old ones before binding the new list
        List<Runnable> choiceSubscriptions = new ArrayList<>();
        Runnable bindChoiceProficiencies = () -> {
            choiceSubscriptions.forEach(Runnable::run);
            choiceSubscriptions.clear();
            for (Proficiency choice : choiceToolProficiencies.getList()) {
                choiceSubscriptions.add(choice.getNameProperty().addListener(_ -> updateProficiencies.run()));
            }
        };

        Runnable bindProficiencies = () -> {
            List<Proficiency> newChoices = new ArrayList<>();
            List<String> newTools = new ArrayList<>();
            for (String equipment : toolProficiencies.getList()) {
                if (SETS.contains(equipment)) {
                    newChoices.add(new Proficiency(RANDOM, equipment));
                } else {
                    newTools.add(equipment);
                }
            }

            for (Proficiency choice : choiceToolProficiencies.getList()) {
                for (Proficiency newChoice : newChoices) {
                    if (newChoice.getGroup().equals(choice.getGroup()) && !choice.getName().equals(RANDOM)) {
                        newChoice.setName(choice.getName());
                        newTools.add(choice.getName());
                    }
                }
            }

            choiceToolProficiencies.setAll(newChoices);

            totalToolProficiencies.setAll(newTools);
        };

        toolProficiencies.addListener((_) -> bindProficiencies.run());
        choiceToolProficiencies.addListener((_) -> bindChoiceProficiencies.run());
        bindProficiencies.run();
    }

    private void bindSpells() {
        for (int i = 0; i < classes.length; i++) {
            selectableSpells.getList().add(new CustomObservableList<>());
            selectableCantrips.getList().add(new CustomObservableList<>());
        }

        // Slots depend on every class, and every class's list depends on the slots: rebuild everything together
        Runnable updateSpells = () -> {
            int maxSpellLevel = updateSpellSlots();
            for (int i = 0; i < classes.length; i++) {
                updateSelectableSpells(i, maxSpellLevel);
            }
        };

        for (int i = 0; i < classes.length; i++) {
            classes[i].addListener(_ -> updateSpells.run());
            subclasses[i].addListener(_ -> updateSpells.run());
            levels[i].addListener(_ -> updateSpells.run());
            // bindSpellcastingAbility runs after this binder, so listen to the ability too
            spellcastingAbilities[i].addListener(_ -> updateSpells.run());
        }
    }

    /** Recomputes the character's spell slots and returns the highest slot level available. */
    private int updateSpellSlots() {
        int fullLevels = 0;
        double halfLevels = 0;
        double thirdLevels = 0;
        int[] extraSlots = new int[spellSlots.length];

        for (int j = 0; j < classes.length; j++) {
            int level = levels[j].get();
            if (level == 0) {
                continue;
            }
            String classe = classes[j].get();
            String subclass = subclasses[j].get();

            int[] casterTypes = {
                GROUPS.getInt("classes", classe, "spell_levels"),
                GROUPS.getInt("classes", classe, "subclasses", subclass, "spell_levels")
            };
            for (int type : casterTypes) {
                switch (type) {
                    case 1 -> fullLevels += level; // Full caster
                    case 2 -> halfLevels += level / 2.0; // Half caster
                    case 3 -> thirdLevels += level / 3.0; // Third caster
                    default -> { }
                }
            }
            addInto(extraSlots, GROUPS.getInts("classes", classe, "spell_slots", String.valueOf(level)));
            addInto(extraSlots, GROUPS.getInts("classes", classe, "subclasses", subclass, "spell_slots", String.valueOf(level)));
        }

        int casterLevel = fullLevels + (int) Math.ceil(halfLevels) + (int) Math.ceil(thirdLevels);
        // copyOf pads to 9 levels in case the data row is shorter
        int[] slots = Arrays.copyOf(GROUPS.getInts("spell_slots", String.valueOf(casterLevel)), spellSlots.length);
        addInto(slots, extraSlots);

        int maxSpellLevel = 0;
        for (int j = 0; j < spellSlots.length; j++) {
            int gained = slots[j] - spellSlots[j].get();
            if (gained > 0) {
                availableSpellSlots[j].set(Math.min(availableSpellSlots[j].get() + gained, slots[j]));
            } else if (availableSpellSlots[j].get() > slots[j]) {
                availableSpellSlots[j].set(slots[j]);
            }
            spellSlots[j].set(slots[j]);
            if (slots[j] > 0) {
                maxSpellLevel = j + 1;
            }
        }
        return maxSpellLevel;
    }

    private void updateSelectableSpells(int index, int maxSpellLevel) {
        String classe = classes[index].get();
        String subclass = subclasses[index].get();
        int ability = getAbilityIndex(spellcastingAbilities[index].get());

        // Which spell list this class uses: its own name, its spell_class, or its subclass's spell_class
        String spellList = classe;
        String classList = GROUPS.getString("classes", classe, "spell_class");
        if (!classList.isEmpty()) {
            spellList = classList;
        }
        String subclassList = GROUPS.getString("classes", classe, "subclasses", subclass, "spell_class");
        boolean fromSubclass = !subclassList.isEmpty();
        if (fromSubclass) {
            spellList = subclassList;
        }

        String change = fromSubclass
            ? GROUPS.getString("classes", classe, "subclasses", subclass, "change")
            : GROUPS.getString("classes", classe, "change");
        boolean limited = fromSubclass
            ? GROUPS.getBoolean("classes", classe, "subclasses", subclass, "limited")
            : GROUPS.getBoolean("classes", classe, "limited");

        List<Spell> newSpells = new ArrayList<>();
        List<Spell> newCantrips = new ArrayList<>();
        for (String spell : SPELLS.getAllSpells()) {
            int spellLevel = SPELLS.getInt(spell, "level");
            if (spellLevel > maxSpellLevel || !Arrays.asList(SPELLS.getStrings(spell, "lists")).contains(spellList)) {
                continue;
            }
            if (spellLevel > 0) {
                newSpells.add(new Spell(spell, change, new String[0], ability, limited));
            } else if (levels[index].get() >= 1) {
                newCantrips.add(new Spell(spell, "LEVEL_UP", new String[0], ability, true));
            }
        }
        selectableSpells.getList().get(index).setAll(newSpells);
        selectableCantrips.getList().get(index).setAll(newCantrips);
    }

    private static void addInto(int[] target, int[] source) {
        for (int i = 0; i < Math.min(target.length, source.length); i++) {
            target[i] += source[i];
        }
    }

    private void bindMaxSpells() {
        for (int i = 0; i < classes.length; i++) {
            int index = i;
            Runnable updateMaxSpells = () -> {
                int[] spellsPerLevel = (GROUPS.getInts("classes", classes[index].get(), "subclasses", subclasses[index].get(), "prepared"));
                int[] cantripsPerLevel = (GROUPS.getInts("classes", classes[index].get(), "subclasses", subclasses[index].get(), "cantrips"));

                if (spellsPerLevel.length == 0) {
                    spellsPerLevel = (GROUPS.getInts("classes", classes[index].get(), "prepared"));
                }
                if (cantripsPerLevel.length == 0) {
                    cantripsPerLevel = (GROUPS.getInts("classes", classes[index].get(), "cantrips"));
                }
                if (levels[index].get() > 0) {
                    if (spellsPerLevel.length > 0) {
                        maxSpells[index].set(spellsPerLevel[levels[index].get() - 1]);
                    } else {
                        maxSpells[index].set(0);
                    }
                    if (cantripsPerLevel.length > 0) {
                        maxCantrips[index].set(cantripsPerLevel[levels[index].get() - 1]);
                    } else {
                        maxCantrips[index].set(0);
                    }
                } else {
                    maxSpells[index].set(0);
                    maxCantrips[index].set(0);
                }
            };
            classes[index].addListener(_ -> updateMaxSpells.run());
            subclasses[index].addListener(_ -> updateMaxSpells.run());
            levels[index].addListener(_ -> updateMaxSpells.run());
        }
    }

    private void bindSpellcastingAbility() {
        for (int i = 0; i < classes.length; i++) {
            int index = i;

            Runnable setSpellcastingAbility = () -> {
                String spellcastingAbility = GROUPS.getString("classes", classes[index].get(), "subclasses", subclasses[index].get(), "spellcasting");
                if (spellcastingAbility.equals("")) {
                    spellcastingAbility = GROUPS.getString("classes", classes[index].get(), "spellcasting");
                }

                if (spellcastingAbility.equals("")) {
                    spellcastingAbilities[index].set("");
                } else {
                    spellcastingAbilities[index].set(spellcastingAbility);
                }
            };

            classes[index].addListener((newVal) -> {
                setSpellcastingAbility.run();
            });
            subclasses[index].addListener((newVal) -> {
                setSpellcastingAbility.run();
            });

            Runnable updateSpellcastingAbility = () -> {
                for (int j = 0; j < ABILITY_NAMES.length; j++) {
                    if (ABILITY_NAMES[j].equals(spellcastingAbilities[index].get())) {
                        spellcastingAbilityModifiers[index].set(abilityModifiers[j].get());
                        spellcastingAttackModifiers[index].set(abilityModifiers[j].get() + proficiencyBonus.get());
                        spellcastingSaveDCs[index].set(8 + spellcastingAttackModifiers[index].get());
                        break;
                    }
                }
            };
            spellcastingAbilities[index].addListener(_ -> updateSpellcastingAbility.run());
            proficiencyBonus.addListener(_ -> updateSpellcastingAbility.run());
            for (int j = 0; j < ABILITY_NAMES.length; j++) {
                abilityModifiers[j].addListener(_ -> updateSpellcastingAbility.run());
            }
        }
    }

    private void bindSubclass() {
        for (int i = 0; i < classes.length; i++) {
            int index = i;
            classes[index].addListener(_ -> {
                subclasses[index].set(RANDOM);
            });
        }
    }

    private void bindHasProficiencies() {
        Runnable updateArmor = () -> {
            for (String prof : armorProficiencies.getList()) {
                if (Arrays.asList(armor.get().getTags()).contains(prof)) {
                    hasArmorProficiency.set(true);
                    return;
                }
            }
            hasArmorProficiency.set(false);
        };
        armorProficiencies.addListener(_ -> updateArmor.run());
        armor.addListener(_ -> updateArmor.run());

        Runnable updateShield = () -> {
            for (String prof : armorProficiencies.getList()) {
                if (prof.equals("SHIELDS")) {
                    hasShieldProficiency.set(true);
                    return;
                }
            }
            hasShieldProficiency.set(false);
        };
        armorProficiencies.addListener(_ -> updateShield.run());
        shield.addListener(_ -> updateShield.run());

        Runnable updateMainHand = () -> {
            // Check if character proficiencies include the main hand weapon
            if (mainHand.get().getNominative().equals("UNARMED_STRIKE")) {
                hasMainProficiency.set(true);
                return;
            } else {
                for (String prof : weaponProficiencies.getList()) {
                    String tag = GROUPS.getString("weapon categories", prof, "tag");
                    String[] attributes = GROUPS.getStrings("weapon categories", prof, "attributes");
                    if (Arrays.asList(mainHand.get().getTags()).contains(tag)) {
                        boolean hasAttributes = true;
                        for (String attribute : attributes) {
                            hasAttributes = false;
                            if (Arrays.asList(mainHand.get().getProperties()).contains(attribute)) {
                                hasMainProficiency.set(true);
                                return;
                            }
                        }
                        if (hasAttributes) {
                            hasMainProficiency.set(true);
                            return;
                        }
                    }
                }
            }
            hasMainProficiency.set(false);
        };
        weaponProficiencies.addListener(_ -> updateMainHand.run());
        mainHand.addListener(_ -> updateMainHand.run());

        Runnable updateOffHand = () -> {
            for (String prof : weaponProficiencies.getList()) {
                String tag = GROUPS.getString("weapon categories", prof, "tag");
                String[] attributes = GROUPS.getStrings("weapon categories", prof, "attributes");
                if (Arrays.asList(offHand.get().getTags()).contains(tag)) {
                    boolean hasAttributes = true;
                    for (String attribute : attributes) {
                        hasAttributes = false;
                        if (Arrays.asList(offHand.get().getProperties()).contains(attribute)) {
                            hasOffProficiency.set(true);
                            return;
                        }
                    }
                    if (hasAttributes) {
                        hasOffProficiency.set(true);
                        return;
                    }
                }
            }
            hasOffProficiency.set(false);
        };
        weaponProficiencies.addListener(_ -> updateOffHand.run());
        offHand.addListener(_ -> updateOffHand.run());
    }

    // Random helpers

    private static int randomInt(int bound) {
        return ThrowManager.getInstance().nextInt(bound);
    }

    /** A random option, ignoring RANDOM, empty and null entries; null if nothing is left. */
    private static String pickRandom(Collection<String> options) {
        List<String> valid = options.stream()
            .filter(option -> option != null && !option.isEmpty() && !option.equals(RANDOM))
            .toList();
        return valid.isEmpty() ? null : valid.get(randomInt(valid.size()));
    }

    /** If target is still RANDOM, replaces it with a random valid option (when there is one). */
    private static void fillIfRandom(ObservableString target, Collection<String> options) {
        if (!RANDOM.equals(target.get())) {
            return;
        }
        String pick = pickRandom(options);
        if (pick != null) {
            target.set(pick);
        }
    }

    private static List<String> valuesOf(ObservableString[] observables) {
        return Arrays.stream(observables).map(ObservableString::get).toList();
    }

    public void addItem(String item) {
        ITEMS.addItem(this, item);
    }

    public GameCharacter duplicate() {
        GameCharacter copy = new GameCharacter();
        copy.gender.set(this.gender.get());
        copy.languageOne.set(this.languageOne.get());
        copy.languageTwo.set(this.languageTwo.get());
        copy.species.set(this.species.get());
        copy.background.set(this.background.get());
        copy.alignment.set(this.alignment.get());
        copy.lineage.set(this.lineage.get());
        copy.size.set(this.size.get());
        copy.name.set(this.name.get());
        for (int i = 0; i < classes.length; i++) {
            copy.classes[i].set(this.classes[i].get());
            copy.levelsShown[i].set(this.levelsShown[i].get());
            copy.subclasses[i].set(this.subclasses[i].get());
            for (int j = 0; j < feats[i].length; j++) {
                copy.feats[i][j].set(this.feats[i][j].get());
                copy.featOnes[i][j].set(this.featOnes[i][j].get());
                copy.featTwos[i][j].set(this.featTwos[i][j].get());
            }
            for (int j = 0; j < fightingStyles[i].length; j++) {
                copy.fightingStyles[i][j].set(this.fightingStyles[i][j].get());
            }
        }
        for (int i = 0; i < classEquipment.length; i++) {
            copy.classEquipment[i].set(this.classEquipment[i].get());
            copy.backgroundEquipment[i].set(this.backgroundEquipment[i].get());
        }

        ArrayList<Proficiency> copyChoiceToolProficiencies = new ArrayList<>();
        for (Proficiency proficiency : choiceToolProficiencies.getList()) {
            copyChoiceToolProficiencies.add(proficiency.copy());
        }
        copy.choiceToolProficiencies.setAll(copyChoiceToolProficiencies);
        ArrayList<Proficiency> copySkillSources = new ArrayList<>();
        for (Proficiency proficiency : skillSources.getList()) {
            copySkillSources.add(proficiency.copy());
        }
        copy.skillSources.setAll(copySkillSources);
        ArrayList<CustomObservableList<Spell>> copySpells = new ArrayList<>();
        for (CustomObservableList<Spell> spellList : spells.getList()) {
            CustomObservableList<Spell> copySpellList = new CustomObservableList<>();
            for (Spell spell : spellList.getList()) {
                copySpellList.add(spell.copy());
            }
            copySpells.add(copySpellList);
        }
        copy.spells.setAll(copySpells);
        ArrayList<CustomObservableList<Spell>> copyCantrips = new ArrayList<>();
        for (CustomObservableList<Spell> spellList : cantrips.getList()) {
            CustomObservableList<Spell> copySpellList = new CustomObservableList<>();
            for (Spell spell : spellList.getList()) {
                copySpellList.add(spell.copy());
            }
            copyCantrips.add(copySpellList);
        }
        copy.cantrips.setAll(copyCantrips);
        ArrayList<Item> copyItems = new ArrayList<>();
        for (Item item : items.getList()) {
            copyItems.add(item.copy());
        }
        copy.items.setAll(copyItems);

        copy.healthMethod.set(this.healthMethod.get());
        copy.health.set(this.health.get());
        copy.temporaryHP.set(this.temporaryHP.get());
        copy.generationMethod.set(this.generationMethod.get());
        for (int i = 0; i < abilityBases.length; i++) {
            copy.abilityBases[i].set(this.abilityBases[i].get());
            copy.abilityPlusOnes[i].set(this.abilityPlusOnes[i].get());
            copy.abilityPlusTwos[i].set(this.abilityPlusTwos[i].get());
        }
        for (int i = 0; i < skillProficiencies.length; i++) {
            copy.skillProficiencies[i].set(this.skillProficiencies[i].get());
            copy.skillExpertises[i].set(this.skillExpertises[i].get());
            copy.customSkills[i].set(this.customSkills[i].get());
            copy.customExpertises[i].set(this.customExpertises[i].get());
        }
        for (int i = 0; i < moneys.length; i++) {
            copy.moneys[i].set(this.moneys[i].get());
        }
        for (int i = 0; i < SPELL_LEVELS; i++) {
            copy.availableSpellSlots[i].set(availableSpellSlots[i].get());
        }
        for (int i = 0; i < MAX_WEAPON_MASTERIES; i++) {
            copy.weaponMasteries[i].set(this.weaponMasteries[i].get());
        }
        copy.mainHand.set(mainHand.get());
        copy.offHand.set(offHand.get());
        copy.armor.set(armor.get());
        copy.shield.set(shield.get());
        copy.finesseAbility.set(finesseAbility.get());
        copy.userDescription.set(userDescription.get());
        copy.portrait.copyFrom(portrait);
        copy.currentHealth.set(currentHealth.get());
        copy.customHealth.set(customHealth.get());
        copy.customAC.set(customAC.get());

        copy.heroicInspiration.set(heroicInspiration.get());
        copy.shortResting.set(shortResting.get());
        copy.longResting.set(longResting.get());
        copy.blinded.set(blinded.get());
        copy.charmed.set(charmed.get());
        copy.deafened.set(deafened.get());
        copy.frightened.set(frightened.get());
        copy.grappled.set(grappled.get());
        copy.incapacitation.set(incapacitation.get());
        copy.incapacitated.set(incapacitated.get());
        copy.invisible.set(invisible.get());
        copy.paralyzed.set(paralyzed.get());
        copy.petrified.set(petrified.get());
        copy.prone.set(prone.get());
        copy.proneness.set(proneness.get());
        copy.restrained.set(restrained.get());
        copy.stunned.set(stunned.get());
        copy.unconscious.set(unconscious.get());
        
        copy.exhaustion.set(exhaustion.get());
        copy.customizedHealth.set(customizedHealth.get());

        return copy;
    }

    public void fill(boolean firstTime) {
        fillIfRandom(gender, List.of(GROUPS.getStrings("genders")));

        List<String> languages = List.of(GROUPS.getStrings("common_languages"));
        fillIfRandom(languageOne, languages.stream().filter(l -> !l.equals(languageTwo.get())).toList());
        fillIfRandom(languageTwo, languages.stream().filter(l -> !l.equals(languageOne.get())).toList());

        fillIfRandom(classes[0], mainClasses.getList());
        fillIfRandom(species, List.of(GROUPS.getStrings("species")));
        fillIfRandom(background, List.of(GROUPS.getStrings("backgrounds")));
        fillIfRandom(alignment, List.of(GROUPS.getStrings("alignments")));
        PortraitCatalog.fillMissing(portrait, species.get(), gender.get()); // after species and gender

        fillLater(firstTime);
    }

    public void fillLater(boolean firstTime) {
        switch (generationMethod.get()) {
            case "STANDARD_ARRAY" -> {
                for (ObservableString abilityBaseShown : abilityBasesShown) {
                    // selectableAbilities shrinks after each pick, so every score is used once
                    fillIfRandom(abilityBaseShown, selectableAbilities.getList());
                }
            }
            case "POINT_BUY" -> {
                List<Integer> candidates = new ArrayList<>();
                do {
                    candidates.clear();
                    for (int i = 0; i < abilityBases.length; i++) {
                        if (availablePluses[i].get()) {
                            candidates.add(i);
                        }
                    }
                    if (!candidates.isEmpty()) {
                        int chosen = candidates.get(randomInt(candidates.size()));
                        abilityBases[chosen].set(abilityBases[chosen].get() + 1);
                    }
                } while (!candidates.isEmpty());
            }
            case RANDOM -> {
                for (int i = 0; i < abilityBasesShown.length; i++) {
                    if (abilityBasesShown[i].get().equals(RANDOM)) {
                        abilityBases[i].set(ThrowManager.getInstance().rollFourDropLowest());
                    }
                }
            }
        }
        generationMethod.set(CUSTOM);

        while (givenBonuses.get() < 3) {
            int randomIndex = randomInt(abilityBases.length);
            int oneOrTwo = randomInt(2);
            if (givenBonuses.get() > 1) {
                oneOrTwo = 0;
            }
            ObservableBoolean abilityPlusOne = abilityPlusOnes[randomIndex];
            ObservableBoolean abilityPlusTwo = abilityPlusTwos[randomIndex];
            ObservableBoolean availablePlusOne = availablePlusOnes[randomIndex];
            ObservableBoolean availablePlusTwo = availablePlusTwos[randomIndex];
            if (oneOrTwo == 0 && !abilityPlusOne.get() && availablePlusOne.get()) {
                abilityPlusOne.set(true);
            } else if (!abilityPlusTwo.get() && availablePlusTwo.get()) {
                abilityPlusTwo.set(true);
            }
        }

        for (int i = 1; i < classes.length; i++) {
            if (classes[i].get().equals(RANDOM)) {
                fillIfRandom(classes[i], selectableClasses.getList());
                if (classes[i].get().equals(RANDOM)) {
                    classes[i].set(NONE); // no class qualifies for multiclassing
                }
            } else if (selectableClasses.isEmpty()) {
                classes[i].set(NONE);
            }
        }

        int requiredLevels = 0;
        for (int i = 0; i < classes.length; i++) {
            if (!classes[i].get().equals(NONE) && levelsShown[i].get().equals(RANDOM)) {
                requiredLevels++;
            }
        }
        for (int i = 0; i < classes.length; i++) {
            int index = i;
            if (!classes[index].get().equals(NONE) && levelsShown[index].get().equals(RANDOM)) {
                int randomLevel = randomInt(20 - totalLevel.get() - requiredLevels + 1) + 1;
                levelsShown[index].set(String.valueOf(randomLevel));
                requiredLevels--;
            }

            fillIfRandom(subclasses[index], selectableSubclasses.getList().get(index).getList());
        }

        fillIfRandom(lineage, valuesOf(selectableLineages));
        fillIfRandom(size, valuesOf(selectableSizes));

        for (int i = 0; i < availableWeaponMasteries.get(); i++) {
            fillIfRandom(weaponMasteries[i], selectableWeaponMasteries.getList());
        }

        for (int k = 0; k < classes.length; k++) {
            int classIndex = k;
            for (int i = 0; i < availableFeats[classIndex].get() && i < feats[classIndex].length; i++) {
                fillIfRandom(feats[classIndex][i], selectableFeats.getList().get(classIndex).getList());
            }

            for (int i = 0; i < availableFeats[classIndex].get() && i < feats[classIndex].length; i++) {
                List<String> featAbilities = valuesOf(featsAbilities[classIndex][i]);
                fillIfRandom(featOnes[classIndex][i], featAbilities);
                fillIfRandom(featTwos[classIndex][i], featAbilities);
            }

            for (int i = 0; i < availableFightingStyles[classIndex].get() && i < fightingStyles[classIndex].length; i++) {
                fillIfRandom(fightingStyles[classIndex][i], selectableFightingStyles.getList().get(classIndex).getList());
            }
        }

        if (name.get().equals("")) {
            String[] availableNames = switch (gender.get()) {
                case "MALE" ->
                    GROUPS.getStrings("species", species.get(), "lineages", lineage.get(), "males");
                case "FEMALE" ->
                    GROUPS.getStrings("species", species.get(), "lineages", lineage.get(), "females");
                default -> new String[0];
            };
            String[] availableLasts = GROUPS.getStrings("species", species.get(), "lineages", lineage.get(), "lasts");

            if (availableNames == null || availableNames.length == 0) {
                availableNames = switch (gender.get()) {
                    case "MALE" -> GROUPS.getStrings("species", species.get(), "males");
                    case "FEMALE" -> GROUPS.getStrings("species", species.get(), "females");
                    default -> new String[0];
                };
            }
            if (availableLasts == null || availableLasts.length == 0) {
                availableLasts = GROUPS.getStrings("species", species.get(), "lasts");
            }

            String firstName = Objects.requireNonNullElse(pickRandom(List.of(availableNames)), "");
            String lastName = Objects.requireNonNullElse(pickRandom(List.of(availableLasts)), "");
            name.set((firstName + " " + lastName).trim());
        }

        List<String> usedProficiencies = new ArrayList<>();
        for (String proficiency : toolProficiencies.getList()) {
            usedProficiencies.add(proficiency);
        }
        for (String proficiency : armorProficiencies.getList()) {
            usedProficiencies.add(proficiency);
        }
        for (String proficiency : weaponProficiencies.getList()) {
            usedProficiencies.add(proficiency);
        }
        for (Proficiency proficiency : choiceToolProficiencies.getList()) {
            if (!proficiency.getName().equals(RANDOM)) {
                usedProficiencies.add(proficiency.getName());
            }
        }
        for (Proficiency choiceToolProficiency : choiceToolProficiencies.getList()) {
            if (choiceToolProficiency.getName().equals(RANDOM)) {
                String[] options = GROUPS.getStrings("sets", choiceToolProficiency.getGroup() );
                // Remove used proficiencies
                List<String> availableOptions = new ArrayList<>();
                for (String option : options) {
                    if (!usedProficiencies.contains(option)) {
                        availableOptions.add(option);
                    }
                }
                String pick = pickRandom(availableOptions);
                if (pick != null) {
                    choiceToolProficiency.setName(pick);
                    usedProficiencies.add(pick);
                }
            }
        }
        
        if (firstTime) {
            if (classEquipment[0].get().equals(RANDOM)) {
                classEquipment[0].set(pickRandom(List.of(classes[0].get(), GOLD)));
            }

            if (classEquipment[0].get().equals(classes[0].get())) {
                String[] equipments = GROUPS.getStrings("classes", classes[0].get(), "equipment");
                int index = 1;
                for (String equipment : equipments) {
                    if (SETS.contains(equipment)) {
                        String[] options = GROUPS.getStrings("sets", equipment );
                        classEquipment[index].set(pickRandom(List.of(options)));
                        index++;
                    }
                }
            }

            if (backgroundEquipment[0].get().equals(RANDOM)) {
                backgroundEquipment[0].set(pickRandom(List.of(background.get(), GOLD)));
            }

            if (backgroundEquipment[0].get().equals(background.get())) {
                String[] equipments = GROUPS.getStrings("backgrounds", background.get(), "equipment");
                int index = 1;
                for (String equipment : equipments) {
                    if (SETS.contains(equipment)) {
                        String[] options = GROUPS.getStrings("sets", equipment );
                        backgroundEquipment[index].set(pickRandom(List.of(options)));
                        index++;
                    }
                }
            }

            switch (classEquipment[0].get()) {
                case GOLD -> {
                    moneys[3].set(moneys[3].get() + GROUPS.getInt("classes", classes[0].get(), "gold"));
                }
                default -> {
                    for (String item : GROUPS.getStrings("classes", classes[0].get(), "equipment")) {
                        addItem(item);
                    }
                    for (int i = 1; i < classEquipment.length; i++) {
                        if (!classEquipment[i].get().equals(RANDOM)) {
                            addItem(classEquipment[i].get());
                        }
                    }
                }
            }

            switch (backgroundEquipment[0].get()) {
                case GOLD -> {
                    moneys[3].set(moneys[3].get() + GROUPS.getInt("backgrounds", background.get(), "gold"));
                }
                default -> {
                    for (String item : GROUPS.getStrings("backgrounds", background.get(), "equipment")) {
                        addItem(item);
                    }
                    for (int i = 1; i < backgroundEquipment.length; i++) {
                        if (!backgroundEquipment[i].get().equals(RANDOM)) {
                            addItem(backgroundEquipment[i].get());
                        }
                    }
                }
            }
        }

        for (int classIndex = 0; classIndex < classes.length; classIndex++) {
            if (!selectableSpells.getList().get(classIndex).isEmpty()
                    && maxSpells[classIndex].get() > spells.getList().get(classIndex).size()) {
                int n = maxSpells[classIndex].get() - spells.getList().get(classIndex).size();
                n = Math.min(n, selectableSpells.getList().get(classIndex).size());
                List<Spell> possibleSpells = new ArrayList<>(selectableSpells.getList().get(classIndex).getList());

                for (int i = 0; i < n; i++) {
                    int randomIndex = randomInt(possibleSpells.size());
                    Spell selectedSpell = possibleSpells.remove(randomIndex);
                    spells.getList().get(classIndex).add(selectedSpell);
                }
            }

            if (!selectableCantrips.getList().get(classIndex).isEmpty()
                    && maxCantrips[classIndex].get() > cantrips.getList().get(classIndex).size()) {
                int n = maxCantrips[classIndex].get() - cantrips.getList().get(classIndex).size();
                n = Math.min(n, selectableCantrips.getList().get(classIndex).size());
                List<Spell> possibleCantrips = new ArrayList<>(selectableCantrips.getList().get(classIndex).getList());

                for (int i = 0; i < n; i++) {
                    int randomIndex = randomInt(possibleCantrips.size());
                    Spell selectedCantrip = possibleCantrips.remove(randomIndex);
                    cantrips.getList().get(classIndex).add(selectedCantrip);
                }
            }
        }

        if (healthMethod.get().equals(RANDOM)) {
            int rolled = 0;
            for (int i = 0; i < classes.length; i++) {
                // The first class's level 1 is already counted in fixedHealth (max hit die)
                int rolls = (i == 0) ? levels[i].get() - 1 : levels[i].get();
                if (rolls > 0 && hitDies[i].get() > 0) {
                    rolled += ThrowManager.getInstance().throwDice(rolls, hitDies[i].get(), 0, false, false);
                }
            }
            customizedHealth.set(rolled);
            healthMethod.set(CUSTOM);
        }
        
        boolean hasRandomSkill = true;
        while (hasRandomSkill) {
            hasRandomSkill = false;
            for (Proficiency skillSource : skillSources.getList()) {
                if (skillSource.getName().equals(RANDOM)) {
                    hasRandomSkill = true;
                    // Collect indices of available, non-proficient skills
                    List<Integer> available = new ArrayList<>();
                    for (int i = 0; i < availableSkills.length; i++) {
                        if (availableSkills[i].get() && !skillProficiencies[i].get()) {
                            available.add(i);
                        }
                    }
                    if (!available.isEmpty()) {
                        int chosen = available.get(randomInt(available.size()));
                        skillProficiencies[chosen].set(true);
                    } else {
                        hasRandomSkill = false;
                    }
                    break; // restart the loop to re-evaluate availability
                }
            }
        }
    }

    public boolean save(boolean newFile, Stage stage) {
        return CharacterSerializer.save(this, newFile, stage);
    }

    public static GameCharacter load(Stage stage) {
        GameCharacter NC = CharacterSerializer.load(stage);
        return NC;
    }

    public static int getSkillIndex(String skill) {
        for (int i = 0; i < SKILL_NAMES.length; i++) {
            if (SKILL_NAMES[i].equals(skill)) {
                return i;
            }
        }
        return 0; // Default to first skill if not found
    }

    public static int getAbilityIndex(String ability) {
        for (int i = 0; i < ABILITY_NAMES.length; i++) {
            if (ABILITY_NAMES[i].equals(ability)) {
                return i;
            }
        }
        return 0; // Default to first ability if not found
    }

    public static String getAbilityName(int index) {
        if (index >= 0 && index < ABILITY_NAMES.length) {
            return ABILITY_NAMES[index];
        }
        return ABILITY_NAMES[0]; // Default to first ability if index is out of bounds
    }
}
