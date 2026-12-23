package me.wyzebb.playerviewdistancecontroller.menu;

import me.wyzebb.playerviewdistancecontroller.data.Storage;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;

public class WorldSelectionMenu extends PaginatedMenu {
    private final Option option;
    public WorldSelectionMenu(PlayerMenuHandler playerMenuHandler, Option option) {
        super(playerMenuHandler);
        this.option = option;
        this.maxItemsPerPage = 18;
    }
    public String getTitle() {
        return "Select World";
    }
    @Override
    public int getTotalSlots() {
        return 27;
    }
    @Override
    public void handleMenu(InventoryClickEvent e) {
        if (e.getCurrentItem().getType() == Material.LIME_WOOL && e.getCurrentItem().getItemMeta().hasLore()) {
            String worldId = e.getCurrentItem().getItemMeta().getLore().get(0);
            playerMenuHandler.setWorldId(worldId);
            playerMenuHandler.setCurrentValue(option.getValues().getOrDefault(worldId, 0));
            new NumberSelectionMenu(playerMenuHandler, option).open();
        } else if (e.getCurrentItem().getType() == Material.DARK_OAK_BUTTON) {
            String displayName = ChatColor.stripColor(e.getCurrentItem().getItemMeta().getDisplayName());

            switch (displayName) {
                case "Back" -> {
                    if (page > 0) showPage(page - 1, Storage.getWorlds(playerMenuHandler.getPlayer()).size());
                }
                case "Next" -> showPage(page + 1, Storage.getWorlds(playerMenuHandler.getPlayer()).size());
                case "Close" -> e.getWhoClicked().closeInventory();
            }
        }
    }
    @Override
    public void setMenuItems() {
        addPageControls();
        ArrayList<Option> options = getOptions();

        for (int i = 0; i < getMaxItemsPerPage(); i++) {
            slotI = getMaxItemsPerPage() * page + i;
            if (slotI >= options.size()) break;

            String id = options.get(i).getName();
            String label;
            try { label = Bukkit.getWorld(UUID.fromString(id)) == null ? id : Bukkit.getWorld(UUID.fromString(id)).getName(); }
            catch (IllegalArgumentException ignored) { label = id; }
            inventory.setItem(i, makeItem(Material.LIME_WOOL, label, id));
        }
    }

    private ArrayList<Option> getOptions() {
        ArrayList<Option> options = new ArrayList<>();

        ArrayList<String> worlds = Storage.getWorlds(playerMenuHandler.getPlayer());

        for (String world : worlds) {
            options.add(new Option(world, Material.LIME_WOOL, new HashMap<>(), Option.OptionType.INTEGER));
        }

        return options;
    }
}
