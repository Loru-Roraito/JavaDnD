package com.dnd.frontend.tooltip;

import java.util.Arrays;
import java.util.List;

import com.dnd.backend.GameCharacter;
import com.dnd.frontend.language.Constants;
import com.dnd.frontend.language.DescriptionManager;
import com.dnd.frontend.language.Glossary;
import com.dnd.frontend.language.TranslationManager;
import com.dnd.utils.items.Item;
import com.dnd.utils.items.Spell;

/** Tooltips and definitions built from game objects (spells, items) rather than read from the glossary. */
public final class GameTooltips {
    private static final String[] COMPONENT_IDS = {"V", "S", "M"}; // same order as Spell.getComponents()
    private static final int MATERIAL = 2;

    private GameTooltips() {}

    // --- Spells ---

    public static TooltipContent spell(Spell spell) {
        RichText tooltip = new RichText()
            .text(translate("PREPARE") + (spell.getLimited() ? " 1 " : " ") + translate("EVERY") + " ")
            .link(spell.getPrepare())
            .text(" (")
            .link(GameCharacter.getAbilityName(spell.getAbility()))
            .text(")\n\n")
            .append(spellDetails(spell));

        RichText definition = new RichText();
        if (spell.getLevel() > 0) {
            definition.link("LEVEL").text(" " + spell.getLevel());
        } else {
            definition.link("CANTRIP");
        }
        definition.text("\n").append(spellDetails(spell));

        return new TooltipContent("SPELL:" + spell.getName(), translate(spell.getName()), tooltip, definition);
    }

    private static RichText spellDetails(Spell spell) {
        RichText text = new RichText().link(spell.getSchool());
        if (spell.getRitual()) {
            text.text(", ").link("RITUAL");
        }
        if (spell.getConcentration()) {
            text.text(", ").link("CONCENTRATION");
        }

        text.text("\n").link("CASTING_TIME").text(": ").text(spell.getTime() + " ").link(spell.getTimeSpan());

        // Plain text: the RANGE entry describes the weapon property, not a spell's range
        int range = spell.getRange();
        if (range > 0) {
            text.text("\n" + translate("RANGE") + ": " + length(range));
        } else if (range == 0) {
            text.text("\n" + translate("RANGE") + ": ").link("TOUCH");
        } else if (range == -1) {
            text.text("\n" + translate("RANGE") + ": ").link("SELF");
        } else {
            text.text("\n" + translate("RANGE") + ": ").link("SPECIAL");
        }

        text.text("\n").link("COMPONENTS").text(": ");
        Boolean[] components = spell.getComponents();
        boolean first = true;
        for (int i = 0; i < components.length && i < COMPONENT_IDS.length; i++) {
            if (!components[i]) {
                continue;
            }
            if (!first) {
                text.text(", ");
            }
            text.link(COMPONENT_IDS[i]);
            if (i == MATERIAL) {
                text.text(" (").append(Glossary.parse(DescriptionManager.getSpellIngredient(spell.getNominative()))).text(")");
            }
            first = false;
        }

        text.text("\n").link("DURATION").text(": ");
        if (!List.of("INSTANTANEOUS", "DISPELLED", "SPECIAL").contains(spell.getDurationSpan())) {
            text.text(spell.getDuration() + " ");
        }
        text.link(spell.getDurationSpan());

        return text.text("\n\n").append(Glossary.parse(DescriptionManager.getSpellDescription(spell.getNominative())));
    }

    // --- Items ---

    public static TooltipContent item(Item item) {
        RichText details = itemDetails(item);
        return new TooltipContent("ITEM:" + item.getName(), translate(item.getName()), details, details);
    }

    private static RichText itemDetails(Item item) {
        RichText description = Glossary.parse(DescriptionManager.getItemDescription(item.getNominative()));
        if (!item.getType().equals("WEAPON")) {
            return description;
        }

        RichText text = new RichText().text(item.getHits() + "d" + item.getDamage());
        String[] properties = item.getProperties();
        String[] tags = item.getTags();

        if (Arrays.asList(properties).contains("VERSATILE")) {
            text.text(" (" + item.getVersatileHits() + "d" + item.getVersatileDamage() + ")");
        }
        for (String attribute : item.getAttributes()) {
            text.text(" ").link(attribute);
        }
        if (!item.getMastery().isEmpty()) {
            text.text(" (").link("MASTERY").text(": ").link(item.getMastery()).text(")");
        }
        if (Arrays.asList(tags).contains("RANGED")) {
            text.text(", ").link("RANGE").text(": " + lengthRange(item.getShortRange(), item.getLongRange()));
        }
        if (Arrays.asList(properties).contains("AMMUNITION")) {
            text.text("\n").link("AMMUNITION").text(": ").link(item.getAmmo());
        }
        if (properties.length > 0) {
            text.text("\n\n").links(properties, ", ");
        }
        if (tags.length > 0) {
            text.text("\n").links(tags, ", ");
        }
        if (!description.isEmpty()) {
            text.text("\n\n").append(description);
        }
        return text;
    }

    // --- Helpers ---

    /** "30 ft" / "9 m" (lengths are stored in feet). */
    private static String length(int feet) {
        return number(feet * Constants.LENGTH_MULTIPLIER) + " " + translate("LENGTH_UNIT");
    }

    /** "80/320 ft" */
    private static String lengthRange(int shortFeet, int longFeet) {
        return (int) (shortFeet * Constants.LENGTH_MULTIPLIER) + "/" + (int) (longFeet * Constants.LENGTH_MULTIPLIER)
            + " " + translate("LENGTH_UNIT");
    }

    /** 9.0 -> "9", 1.5 -> "1.5" */
    private static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static String translate(String key) {
        return TranslationManager.getTranslation(key);
    }
}
