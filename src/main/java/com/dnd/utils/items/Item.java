package com.dnd.utils.items;

import java.util.Locale;

import com.dnd.backend.ItemManager;
import com.dnd.utils.observables.ObservableString;
import com.dnd.utils.observables.ObservableInteger;

public class Item implements MyItems<Item> {
    private final ObservableString name;
    private final String type;
    private final String[] tags;

    private final ObservableInteger quantity = new ObservableInteger(1);
    
    // Weapons attributes
    private final int hits;
    private final int damage;
    private final int versatileHits;
    private final int versatileDamage;
    private final int shortRange;
    private final int longRange;
    private final String mastery;
    private final String ammo;
    private final String[] attributes;
    private final String[] properties;

    // Armors attributes
    private final int armorClass;
    private final int dexterity;
    private final int strength;
    private final boolean stealth;

    @Override
    public String getName() {
        return name.get();
    }

    @Override
    public void setName(String value) {
        name.set(value);
    }

    @Override
    public Item copy() {
        return new Item(name.get(), quantity.get());
    }

    @Override
    public ObservableString getNameProperty() {
        return name;
    }

    public Item(String nominative, int quantity) {
        this(nominative);
        this.quantity.set(quantity);
    }

    public Item(String nominative) {
        name = new ObservableString(nominative);

        type = getString(nominative, "type");
        tags = getStrings(nominative, "tags");

        hits = getInt(nominative, "hits");
        damage = getInt(nominative, "damage");
        versatileHits = getInt(nominative, "versatileHits");
        versatileDamage = getInt(nominative, "versatileDamage");
        shortRange = getInt(nominative, "shortRange");
        longRange = getInt(nominative, "longRange");
        mastery = getString(nominative, "mastery");
        ammo = getString(nominative, "ammo");

        attributes = getStrings(nominative, "attributes");
        properties = getStrings(nominative, "properties");

        armorClass = getInt(nominative, "armorClass");
        dexterity = getInt(nominative, "dexterity");
        strength = getInt(nominative, "strength");
        stealth = getBoolean(nominative, "stealth");
    }

    public void setQuantity(int quantity) {
        this.quantity.set(quantity);
    }

    public ObservableInteger getQuantityProperty() {
        return quantity;
    }

    public int getQuantity() {
        return quantity.get();
    }

    public String getNominative() {
        return name.get();
    }

    public String getType() {
        return type;
    }

    public String getAmmo() {
        return ammo;
    }
    
    public String getMastery() {
        return mastery;
    }

    public String[] getProperties() {
        return properties;
    }

    public String[] getTags() {
        return tags;
    }

    public String[] getAttributes() {
        return attributes;
    }

    public int getShortRange() {
        return shortRange;
    }

    public int getLongRange() {
        return longRange;
    }

    public int getArmorClass() {
        return armorClass;
    }
    
    public int getDexterity() {
        return dexterity;
    }

    public int getStrength() {
        return strength;
    }

    public int getHits() {
        return hits;
    }

    public int getDamage() {
        return damage;
    }

    public int getVersatileHits() {
        return versatileHits;
    }

    public int getVersatileDamage() {
        return versatileDamage;
    }

    public boolean getStealth() {
        return stealth;
    }

    /** Items are the same if their names match, ignoring case. */
    @Override
    public boolean equals(Object o) {
        return o instanceof Item other && name.get().equalsIgnoreCase(other.name.get());
    }

    @Override
    public int hashCode() {
        return name.get().toLowerCase(Locale.ROOT).hashCode();
    }

    private String getString(String... group) {
        return ItemManager.getInstance().getString(group);
    }

    private String[] getStrings(String... group) {
        return ItemManager.getInstance().getStrings(group);
    }

    private int getInt(String... group) {
        return ItemManager.getInstance().getInt(group);
    }

    private boolean getBoolean(String... group) {
        return ItemManager.getInstance().getBoolean(group);
    }
}