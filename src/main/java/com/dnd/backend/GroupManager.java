package com.dnd.backend;

import java.util.Arrays;
import java.util.Set;

public class GroupManager extends Manager {
    private static final GroupManager instance = new GroupManager();
    private static final Set<String> SELECTABLE_FEAT_TYPES = Set.of("ORIGIN", "GENERAL", "EPIC_BOON");

    private String[] selectableFeats;

    private GroupManager() {
        initialize();
    }

    public static GroupManager getInstance() {
        return instance;
    }

    @Override
    protected void onReload() {
        selectableFeats = null;
    }

    @Override
    protected String getJsonFileName() {
        return "groups.json";
    }

    public String[] getSelectableFeats() {
        if (selectableFeats == null) {
            selectableFeats = Arrays.stream(getStrings("feats"))
                .filter(feat -> SELECTABLE_FEAT_TYPES.contains(getString("feats", feat, "type")))
                .toArray(String[]::new);
        }
        return selectableFeats.clone();
    }

    public String[] getRepeatableFeats() {
        return Arrays.stream(getSelectableFeats())
            .filter(feat -> getBoolean("feats", feat, "repeatable"))
            .toArray(String[]::new);
    }

    public String[] getOriginFeats() {
        return Arrays.stream(getSelectableFeats())
            .filter(feat -> getString("feats", feat, "type").equals("ORIGIN"))
            .toArray(String[]::new);
    }
}
