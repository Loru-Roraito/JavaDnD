package com.dnd.content;

import com.dnd.backend.GroupManager;
import com.dnd.backend.ItemManager;
import com.dnd.backend.Manager;
import com.dnd.backend.SpellManager;
import com.dnd.backend.TraitManager;

/**
 * The kinds of game elements that can be created in the "Custom content" tab, and where each one is stored.
 *
 * <p>Every element has an ID (e.g. CLASS_BARBARIAN). Its data goes into a JSON file at
 * {@code path} (lineages and subclasses sit inside their species / class, see {@link #hasParent()}),
 * its name into translations_LANG.properties and its description into {@code descriptionFile}.
 */
public enum ContentType {
    ITEM("items.json", "ITEM_", "itemDescriptions", ""),
    BACKGROUND("groups.json", "BACKGROUND_", "glossary", ".text", "backgrounds"),
    FEAT("groups.json", "FEAT_", "glossary", ".text", "feats"),
    FIGHTING_STYLE("groups.json", "FIGHTING_STYLE_", "traitDescriptions", "", "fighting_styles"),
    SPECIES("groups.json", "SPECIES_", "glossary", ".text", "species"),
    LINEAGE("groups.json", "LINEAGE_", "glossary", ".text", "species", null, "lineages"),
    CLASS("groups.json", "CLASS_", "glossary", ".text", "classes"),
    SUBCLASS("groups.json", "SUBCLASS_", "glossary", ".text", "classes", null, "subclasses"),
    SPELL("spells.json", "SPELL_", "spellDescriptions", ""),
    TRAIT("traits.json", "", "traitDescriptions", "");

    private final String jsonFile;
    private final String prefix;
    private final String descriptionFile;
    private final String descriptionSuffix;
    private final String[] path; // null marks the parent's ID

    ContentType(String jsonFile, String prefix, String descriptionFile, String descriptionSuffix, String... path) {
        this.jsonFile = jsonFile;
        this.prefix = prefix;
        this.descriptionFile = descriptionFile;
        this.descriptionSuffix = descriptionSuffix;
        this.path = path;
    }

    public String jsonFile() {
        return jsonFile;
    }

    /** Start of the IDs of this type ("CLASS_"). Traits have none. */
    public String prefix() {
        return prefix;
    }

    /** Base name of the properties file with the descriptions ("glossary", "itemDescriptions"...). */
    public String descriptionFile() {
        return descriptionFile;
    }

    /** Key of the description: the ID plus this (".text" for glossary definitions). */
    public String descriptionKey(String id) {
        return id + descriptionSuffix;
    }

    /** True for lineages (inside a species) and subclasses (inside a class). */
    public boolean hasParent() {
        for (String step : path) {
            if (step == null) {
                return true;
            }
        }
        return false;
    }

    /** The type of the parent, for lineages and subclasses. */
    public ContentType parentType() {
        return switch (this) {
            case LINEAGE -> SPECIES;
            case SUBCLASS -> CLASS;
            default -> null;
        };
    }

    /** Path of the object that holds all the elements of this type, e.g. {"classes", "CLASS_FIGHTER", "subclasses"}. */
    public String[] containerPath(String parent) {
        String[] result = path.clone();
        for (int i = 0; i < result.length; i++) {
            if (result[i] == null) {
                result[i] = parent;
            }
        }
        return result;
    }

    public Manager manager() {
        return switch (jsonFile) {
            case "items.json" -> ItemManager.getInstance();
            case "spells.json" -> SpellManager.getInstance();
            case "traits.json" -> TraitManager.getInstance();
            default -> GroupManager.getInstance();
        };
    }
}
