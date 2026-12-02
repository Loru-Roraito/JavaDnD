package com.dnd.utils;

import java.util.Random;

public final class ThrowManager {
    private static final ThrowManager INSTANCE = new ThrowManager();
    private final Random random = new Random(); // The one random source of the app

    private ThrowManager() {}

    public static ThrowManager getInstance() {
        return INSTANCE;
    }

    /** Uniform random int in [0, bound). */
    public int nextInt(int bound) {
        return random.nextInt(bound);
    }

    /**
     * A d20 test. The caller resolves the character-dependent parts (exhaustion, armor penalty).
     * override is "ADVANTAGE", "DISADVANTAGE" or "NONE" to force the outcome; anything else uses the given flags.
     */
    public int rollD20Test(int bonus, boolean advantage, boolean disadvantage, int exhaustion, String override) {
        boolean adv = switch (override) {
            case "ADVANTAGE" -> true;
            case "DISADVANTAGE", "NONE" -> false;
            default -> advantage;
        };
        boolean disadv = switch (override) {
            case "DISADVANTAGE" -> true;
            case "ADVANTAGE", "NONE" -> false;
            default -> disadvantage;
        };
        return throwDice(1, 20, bonus - exhaustion * 2, adv, disadv);
    }

    public int throwDice(int times, int size, int bonus, boolean advantage, boolean disadvantage) {
        if (size <= 0) {
            throw new IllegalArgumentException("Die size must be greater than 0");
        }
        if (times <= 0) {
            throw new IllegalArgumentException("Number of rolls (times) must be greater than 0");
        }

        int total = 0;
        for (int i = 0; i < times; i++) {
            if (advantage && !disadvantage) {
                total += Math.max(singleRoll(size), singleRoll(size));
            } else if (disadvantage && !advantage) {
                total += Math.min(singleRoll(size), singleRoll(size));
            } else {
                total += singleRoll(size);
            }
        }
        return total + bonus;
    }

    /** 4d6, drop the lowest. */
    public int rollFourDropLowest() {
        int[] rolls = random.ints(4, 1, 7).sorted().toArray();
        return rolls[1] + rolls[2] + rolls[3];
    }

    private int singleRoll(int size) {
        return random.nextInt(size) + 1;
    }
}
