package com.dnd.utils.items;

import com.dnd.backend.GameCharacter;
import com.dnd.backend.TraitManager;
import com.dnd.utils.observables.ObservableInteger;
import com.dnd.utils.observables.ObservableString;

import java.util.ArrayList;
import java.util.List;

public class Trait implements MyItems<Trait> {
    private final GameCharacter character;
    private final ObservableString name;

    private final ObservableInteger charge;
    private final ObservableInteger chargesLeft;
    private final ObservableInteger damage;

    private final ObservableInteger level;

    private final List<Runnable> subscriptions = new ArrayList<>();
    
    @Override
    public String getName() {
        return name.get();
    }

    @Override
    public void setName(String value) {
        name.set(value);
    }

    @Override
    public Trait copy() {
        Trait newTrait = new Trait(character, name.get(), level);
        newTrait.getChargesLeft().set(chargesLeft.get());
        return newTrait;
    }

    @Override
    public ObservableString getNameProperty() {
        return name;
    }

    /** Same trait at the same level. Not equals(): the level is mutable, so it would make a poor hashCode. */
    public boolean isSameAs(Trait other) {
        return name.get().equals(other.name.get()) && level.get().equals(other.level.get());
    }

    public Trait(GameCharacter character, String name) {
        this(character, name, new ObservableInteger(0));
    }

    public Trait(GameCharacter character, String nominative, ObservableInteger level) {
        this.character = character;
        name = new ObservableString(nominative);
        this.level = level;
        
        int[] charges = getTraitInts(nominative, "charges");
        String chargeAbility = getTraitString(nominative, "chargeAbility");
        if (charges.length != 0) {
            charge = new ObservableInteger(charges[level.get()]);
            chargesLeft = new ObservableInteger(charge.get());
            subscriptions.add(level.addListener((newVal) -> {
                charge.set(charges[newVal]);
                if (chargesLeft.get() > charge.get()) {
                    chargesLeft.set(charge.get());
                }
            }));
        } else if (!chargeAbility.equals("")) {
            charge = character.getAbilityModifier(GameCharacter.getAbilityIndex(chargeAbility));
            chargesLeft = new ObservableInteger(charge.get());
            subscriptions.add(charge.addListener((newVal) -> {
                if (chargesLeft.get() > newVal) {
                    chargesLeft.set(newVal);
                }
            }));
        } else {
            charge = new ObservableInteger(-1);
            chargesLeft = new ObservableInteger(-1);
        }

        int[] damages = getTraitInts(nominative, "damages");
        if (damages.length != 0) {
            damage = new ObservableInteger(damages[level.get()]);
            subscriptions.add(level.addListener((newVal) -> damage.set(damages[newVal])));
        } else {
            damage = new ObservableInteger(0);
        }

        int shortRest = getTraitInt(nominative, "short_rest");
        int longRest = getTraitInt(nominative, "long_rest");

        subscriptions.add(character.isShortResting().addListener(isResting -> {
            if (isResting) {
                recover(shortRest);
            }
        }));
        subscriptions.add(character.isLongResting().addListener(isResting -> {
            if (isResting) {
                recover(longRest);
            }
        }));
    }

    /** Restores charges after a rest. -1 means "all of them", 0 means "none". */
    private void recover(int amount) {
        if (amount == 0 || chargesLeft.get() >= charge.get()) {
            return;
        }
        chargesLeft.set(amount == -1 ? charge.get() : Math.min(chargesLeft.get() + amount, charge.get()));
    }

    /** Stops listening to the character. Call when the trait is dropped. */
    public void dispose() {
        subscriptions.forEach(Runnable::run);
        subscriptions.clear();
    }

    public ObservableInteger getChargesLeft() {
        return chargesLeft;
    }

    public ObservableInteger getCharge() {
        return charge;
    }

    public ObservableInteger getDamage() {
        return damage;
    }

    public String getNominative() {
        return name.get();
    }

    public ObservableInteger getLevel() {
        return level;
    }

    private String getTraitString(String... key) {
        return TraitManager.getInstance().getString(key);
    }

    private int getTraitInt(String... key) {
        return TraitManager.getInstance().getInt(key);
    }

    private int[] getTraitInts(String... key) {
        return TraitManager.getInstance().getInts(key);
    }
}
