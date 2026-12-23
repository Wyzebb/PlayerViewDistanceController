package me.wyzebb.playerviewdistancecontroller.listeners;

import me.wyzebb.playerviewdistancecontroller.menu.Menu;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryHolder;

public class MenuListener implements Listener {
    @EventHandler
    public void onMenuDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }
    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        me.wyzebb.playerviewdistancecontroller.menu.MenuHandlerUtility.remove(e.getPlayer());
    }
    @EventHandler
    public void onMenuClick(InventoryClickEvent e){
        InventoryHolder holder = e.getInventory().getHolder();
        if (holder instanceof Menu menu) {
            e.setCancelled(true);
            if (e.getClickedInventory() == e.getView().getTopInventory() && e.getCurrentItem() != null && e.getCurrentItem().getType() != org.bukkit.Material.AIR) {
                menu.handleMenu(e);
            }
        }
    }
}
