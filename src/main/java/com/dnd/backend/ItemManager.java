package com.dnd.backend;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.dnd.utils.items.Item;
import com.dnd.utils.items.ItemEntry;
import com.dnd.utils.observables.ObservableInteger;

public class ItemManager extends Manager {
    // Must come before instance: the constructor uses them
    private static final GroupManager GROUPS = GroupManager.getInstance();
    /** Index matches GameCharacter's money array. */
    private static final List<String> COINS = List.of("COPPER", "SILVER", "ELECTRUM", "GOLD", "PLATINUM");
    private static final ItemManager instance = new ItemManager();

    private Set<String> sets = new HashSet<>(Arrays.asList(GROUPS.getStrings("sets"))); // choose one element
    private Set<String> packages = new HashSet<>(Arrays.asList(GROUPS.getStrings("packages"))); // take all elements
    private final Map<String, String[]> namesByType = new HashMap<>();
    private String[] allItems;

    private ItemManager() {
        initialize();
    }

    public static ItemManager getInstance() {
        return instance;
    }

    @Override
    protected void onReload() {
        sets = new HashSet<>(Arrays.asList(GROUPS.getStrings("sets")));
        packages = new HashSet<>(Arrays.asList(GROUPS.getStrings("packages")));
        namesByType.clear();
        allItems = null;
    }

    @Override
    protected String getJsonFileName() {
        return "items.json";
    }

    private String[] getItemsOfType(String... types) {
        String cacheKey = String.join(",", types);
        return namesByType.computeIfAbsent(cacheKey, _ -> {
            Set<String> wanted = Set.of(types);
            return Arrays.stream(getRootKeys())
                .filter(name -> wanted.contains(getString(name, "type")))
                .toArray(String[]::new);
        }).clone();
    }

    public String[] getTools() {
        return getItemsOfType("TOOL", "TOOL_TYPE");
    }

    public String[] getAllWeapons() {
        return getItemsOfType("WEAPON");
    }

    public String[] getAmmos() {
        return getItemsOfType("AMMO");
    }

    public String[] getAllItems() {
        if (allItems == null) {
            allItems = Arrays.stream(getRootKeys())
                .filter(name -> !getBoolean(name, "skip"))
                .toArray(String[]::new);
        }
        return allItems.clone();
    }

    public void addItem(GameCharacter character, String text) {
        if (text == null || text.isBlank() || sets.contains(text)) {
            return;
        }

        if (packages.contains(text)) {
            for (String content : GROUPS.getStrings("packages", text)) {
                addItem(character, content);
            }
            return;
        }

        ItemEntry entry = ItemEntry.parse(text);
        int coin = COINS.indexOf(entry.name());
        if (coin >= 0) {
            ObservableInteger money = character.getMoney(coin);
            money.set(money.get() + entry.quantity());
            return;
        }

        Item item = new Item(entry.name(), entry.quantity());
        for (Item existing : character.getItems().getList()) {
            if (existing.equals(item)) {
                existing.setQuantity(existing.getQuantity() + item.getQuantity());
                return;
            }
        }
        character.getItems().add(item);
    }
}
