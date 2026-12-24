package dev.wyzebb.playerviewdistancecontroller.listeners;

import dev.wyzebb.playerviewdistancecontroller.menu.Menu;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public class MenuListener implements Listener {
    @EventHandler
    public void onMenuDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof Menu) event.setCancelled(true);
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Menu menu)) return;

        event.setCancelled(true);
        // Raw slots below the menu's size are in the menu rather than the viewer's own inventory
        if (event.getRawSlot() >= 0 && event.getRawSlot() < event.getInventory().getSize()) menu.click(event.getRawSlot());
    }
}
