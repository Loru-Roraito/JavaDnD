package com.dnd.backend;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Knows which portrait pieces exist in resources/art and which colors they can take.
 *
 * File names: {SPECIES}_{GENDER}_{LAYER}[_{variant}[D|L]].png, e.g. HUMAN_F_HAIR_2D.png
 *  - SPECIES is the species key without "SPECIES_" (SPECIES_HUMAN -> HUMAN)
 *  - GENDER is the first letter of the gender key (FEMALE -> F, MALE -> M)
 *  - a layer without a number (HUMAN_F_BASE.png) is a single fixed piece
 *  - D / L: the same piece drawn for a dark or a light color; the one matching the chosen color is used,
 *    and when only one of them exists that one is used
 * New species, genders and variants are found automatically: just add the files.
 */
public final class PortraitCatalog {
    private static final String ART_FOLDER = "/art/";
    private static final String EXTENSION = ".png";
    private static final int MAX_VARIANTS = 99;

    /** The colors a player picks. Each layer is tinted with one of them. */
    public enum Tint {
        SKIN, HAIR, EYES;

        /** The Portrait key of this color ("COLOR_HAIR"), distinct from the layer keys ("HAIR"). */
        public String key() {
            return "COLOR_" + name();
        }
    }

    /** Portrait layers, drawn in declaration order (the first is at the bottom). */
    public enum Layer {
        BASE(Tint.SKIN),
        EAR(Tint.SKIN),
        NOSE(Tint.SKIN),
        MOUTH(Tint.SKIN),
        EYES(Tint.EYES),
        BROWS(Tint.HAIR),
        HAIR(Tint.HAIR);

        public final Tint tint;

        Layer(Tint tint) {
            this.tint = tint;
        }
    }

    // Palettes the random portrait picks from. The color pickers allow any color.
    private static final String[] SKIN_COLORS = {
        "#ffe0c4", "#f6d0b1", "#eabd98", "#d9a47c", "#c68a62", "#a86f48", "#8a5536", "#6b3f27", "#4f2d1c"
    };
    private static final String[] HAIR_COLORS = {
        "#1c1714", "#3b2a20", "#5a3b26", "#7d5233", "#a5703f", "#c9a065", "#e6cc8f", "#a33b20", "#c8c3bd", "#f2efe9"
    };
    private static final String[] EYE_COLORS = {
        "#3d2616", "#6b4423", "#8c6a3a", "#4f7a3a", "#5e8c7a", "#3f6d9e", "#7fa6c9", "#8a8f94"
    };
    /** Species whose skin isn't drawn from the default palette. */
    private static final Map<String, String[]> SPECIES_SKIN_COLORS = Map.of(
        "TIEFLING", new String[] {"#b23a3a", "#8e2f4f", "#c25a3c", "#6f4a8a", "#d07a6a"},
        "ORC", new String[] {"#6f8f4e", "#5a7a46", "#8a9a5b", "#7a8478", "#4e6b43"},
        "GOLIATH", new String[] {"#a7a9ac", "#8d8f94", "#b9b2a6", "#7c7f86"},
        "DRAGONBORN", new String[] {"#a63a2c", "#2f6f9e", "#3f7f45", "#c9a03a", "#e3e3e3", "#3a3a3a", "#b07a3a"}
    );

    private static final Map<String, Boolean> EXISTS = new ConcurrentHashMap<>();

    private PortraitCatalog() {}

    /** "HUMAN_F" for SPECIES_HUMAN / FEMALE, or null when species or gender isn't decided yet. */
    public static String prefix(String species, String gender) {
        if (species == null || gender == null || species.isEmpty() || gender.isEmpty()
            || species.equals("RANDOM") || gender.equals("RANDOM")) {
            return null;
        }
        String speciesPart = species.startsWith("SPECIES_") ? species.substring("SPECIES_".length()) : species;
        return speciesPart + "_" + gender.charAt(0);
    }

    /** Whether there is any art for this species and gender. */
    public static boolean hasArt(String prefix) {
        return prefix != null && exists(prefix + "_" + Layer.BASE + EXTENSION);
    }

    /** How many variants of a layer exist (0 if none). A fixed piece without number counts as 1. */
    public static int variants(String prefix, Layer layer) {
        if (prefix == null) {
            return 0;
        }
        int count = 0;
        while (count < MAX_VARIANTS && file(prefix, layer, count + 1, true) != null) {
            count++;
        }
        if (count == 0 && exists(prefix + "_" + layer + EXTENSION)) {
            return 1;
        }
        return count;
    }

    /**
     * The resource path of a layer's piece, or null if missing.
     * dark chooses between the D and L drawings when both exist.
     */
    public static String file(String prefix, Layer layer, int variant, boolean dark) {
        String name = prefix + "_" + layer + "_" + variant;
        String[] candidates = dark
            ? new String[] {name + "D", name + "L", name}
            : new String[] {name + "L", name + "D", name};
        for (String candidate : candidates) {
            if (exists(candidate + EXTENSION)) {
                return ART_FOLDER + candidate + EXTENSION;
            }
        }
        if (variant == 1 && exists(prefix + "_" + layer + EXTENSION)) {
            return ART_FOLDER + prefix + "_" + layer + EXTENSION;
        }
        return null;
    }

    public static String[] palette(Tint tint, String species) {
        return switch (tint) {
            case SKIN -> {
                String speciesPart = species != null && species.startsWith("SPECIES_")
                    ? species.substring("SPECIES_".length()) : species;
                yield SPECIES_SKIN_COLORS.getOrDefault(speciesPart, SKIN_COLORS).clone();
            }
            case HAIR -> HAIR_COLORS.clone();
            case EYES -> EYE_COLORS.clone();
        };
    }

    /** The color used when none was chosen (e.g. characters saved before portraits existed). */
    public static String defaultColor(Tint tint, String species) {
        String[] colors = palette(tint, species);
        return colors[colors.length / 2];
    }

    /** Whether a "#rrggbb" color counts as dark, to pick the D or L drawing. */
    public static boolean isDark(String hex) {
        int rgb = parseColor(hex, 0x808080);
        int r = (rgb >> 16) & 0xff;
        int g = (rgb >> 8) & 0xff;
        int b = rgb & 0xff;
        return 0.299 * r + 0.587 * g + 0.114 * b < 128;
    }

    /** "#rrggbb" -> 0xrrggbb, or fallback when the text isn't a color. */
    public static int parseColor(String hex, int fallback) {
        if (hex == null || !hex.matches("#[0-9a-fA-F]{6}")) {
            return fallback;
        }
        return Integer.parseInt(hex.substring(1), 16);
    }

    /** Picks every color and variant at random. */
    public static void randomize(Portrait portrait, String species, String gender) {
        fill(portrait, species, gender, true);
    }

    /** Picks at random only the colors and variants that aren't chosen yet. */
    public static void fillMissing(Portrait portrait, String species, String gender) {
        fill(portrait, species, gender, false);
    }

    private static void fill(Portrait portrait, String species, String gender, boolean overwrite) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (Tint tint : Tint.values()) {
            if (overwrite || portrait.get(tint.key()).get().isEmpty()) {
                String[] colors = palette(tint, species);
                portrait.get(tint.key()).set(colors[random.nextInt(colors.length)]);
            }
        }
        String prefix = prefix(species, gender);
        for (Layer layer : Layer.values()) {
            int count = variants(prefix, layer);
            if (count > 0 && (overwrite || portrait.get(layer.name()).get().isEmpty())) {
                portrait.get(layer.name()).set(String.valueOf(random.nextInt(count) + 1));
            }
        }
    }

    private static boolean exists(String fileName) {
        return EXISTS.computeIfAbsent(fileName,
            name -> PortraitCatalog.class.getResource(ART_FOLDER + name) != null);
    }
}
