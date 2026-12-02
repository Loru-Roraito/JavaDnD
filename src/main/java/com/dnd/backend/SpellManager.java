package com.dnd.backend;

public class SpellManager extends Manager {
    private static final SpellManager instance = new SpellManager();

    private String[] allSpells;

    private SpellManager() {
        initialize();
    }

    public static SpellManager getInstance() {
        return instance;
    }

    @Override
    protected void onReload() {
        allSpells = null;
    }

    @Override
    protected String getJsonFileName() {
        return "spells.json";
    }

    public String[] getAllSpells() {
        if (allSpells == null) {
            allSpells = getRootKeys();
        }
        return allSpells.clone();
    }
}
