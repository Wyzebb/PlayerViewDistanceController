package dev.wyzebb.playerviewdistancecontroller.menu;

import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** An inventory made of buttons. Clicks run the clicked button's action and never move items. */
public abstract class Menu implements InventoryHolder {
    protected final Player viewer;

    private final Map<Integer, Runnable> actions = new HashMap<>();
    private Inventory inventory;

    protected Menu(Player viewer) {
        this.viewer = viewer;
    }

    protected abstract String getTitle();
    protected abstract int getTotalSlots();
    protected abstract void addButtons();

    /** Shows the menu to the viewer. */
    public void open() {
        inventory = Bukkit.createInventory(this, getTotalSlots(), getTitle());
        addButtons();
        viewer.openInventory(inventory);
    }

    /** Updates the buttons without closing the menu. */
    protected void refresh() {
        inventory.clear();
        actions.clear();
        addButtons();
    }

    /** Runs the action of the button in a slot, if there is one. */
    public void click(int slot) {
        // The viewer could have lost access since opening the menu
        if (!viewer.hasPermission("pvdc.set-others")) {
            viewer.closeInventory();
            return;
        }

        final Runnable action = actions.get(slot);
        if (action != null) action.run();
    }

    protected void setButton(int slot, ItemStack item, Runnable action) {
        inventory.setItem(slot, item);
        if (action != null) actions.put(slot, action);
    }

    protected static ItemStack createItem(Material material, String name, String... lore) {
        final ItemStack item = new ItemStack(material);
        final ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(List.of(lore));
        item.setItemMeta(meta);
        return item;
    }

    /** Gets text for a saved distance, where 0 means nothing is saved. */
    protected static String getDistanceText(int distance) {
        return distance > 0 ? MessageProcessor.getText("menu-value", "chunks", distance) : MessageProcessor.getText("menu-not-set");
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
