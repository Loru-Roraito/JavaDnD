package com.dnd.utils.items;

import java.util.Arrays;
import java.util.Objects;

import com.dnd.backend.SpellManager;
import com.dnd.utils.observables.ObservableString;

public class Spell implements MyItems<Spell> {
    private final ObservableString name;
    private final String school;
    private final String timeSpan;
    private final String durationSpan;
    private final String prepare; // When you can prepare the spell
    private final String[] focus; // Types of focus that can be used

    private final int level;
    private final int ability;
    private final int range;
    private final int time;
    private final int duration;

    private final boolean concentration;
    private final boolean ritual;
    private final boolean limited; // Only one limited spell's preparation can be changed at a time
    private final Boolean[] components; // Verbal, somatic, material

    @Override
    public String getName() {
        return name.get();
    }

    @Override
    public void setName(String value) {
        name.set(value);
    }

    @Override
    public Spell copy() {
        return new Spell(name.get(), prepare, focus, ability, limited);
    }

    @Override
    public ObservableString getNameProperty() {
        return name;
    }

    public Spell(String nominative, String prepare, String[] focus, int ability, boolean limited) {
        name = new ObservableString(nominative);
        this.prepare = prepare;
        this.focus = focus;
        this.ability = ability;
        this.limited = limited;
        
        SpellManager spells = SpellManager.getInstance();
        school = spells.getString(nominative, "school");
        time = spells.getInt(nominative, "time");
        timeSpan = spells.getString(nominative, "time_span");
        duration = spells.getInt(nominative, "duration");
        durationSpan = spells.getString(nominative, "duration_span");
        level = spells.getInt(nominative, "level");
        range = spells.getInt(nominative, "range");
        concentration = spells.getBoolean(nominative, "concentration");
        ritual = spells.getBoolean(nominative, "ritual");
        components = spells.getBooleans(nominative, "components");
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Spell other
            && name.get().equals(other.name.get())
            && prepare.equals(other.prepare)
            && ability == other.ability
            && limited == other.limited
            && Arrays.equals(focus, other.focus);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name.get(), prepare, ability, limited) * 31 + Arrays.hashCode(focus);
    }

    public String getNominative() {
        return name.get();
    }

    public String getPrepare() {
        return prepare;
    }

    public String[] getFocus() {
        return focus;
    }

    public int getAbility() {
        return ability;
    }

    public boolean getLimited() {
        return limited;
    }

    public int getLevel() {
        return level;
    }

    public String getSchool() {
        return school;
    }

    public boolean getConcentration() {
        return concentration;
    }

    public boolean getRitual() {
        return ritual;
    }

    public String getTimeSpan() {
        return timeSpan;
    }

    public int getTime() {
        return time;
    }

    public String getDurationSpan() {
        return durationSpan;
    }

    public int getDuration() {
        return duration;
    }

    public int getRange() {
        return range;
    }

    public Boolean[] getComponents() {
        return components;
    }
}
