package dev.wyzebb.playerviewdistancecontroller.listeners;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Detects world changes on Folia, which doesn't call PlayerChangedWorldEvent. */
public class FoliaWorldListener implements Listener {
    private final Map<UUID, UUID> lastWorlds = new ConcurrentHashMap<>();

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        lastWorlds.put(event.getPlayer().getUniqueId(), event.getPlayer().getWorld().getUID());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        lastWorlds.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAddToWorld(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        // Wait until the player has finished being added. This is also called for teleports within a world
        plugin.getFoliaLib().getScheduler().runAtEntityLater(player, () -> {
            final UUID world = player.getWorld().getUID();
            final UUID previous = lastWorlds.replace(player.getUniqueId(), world);
            if (previous != null && !previous.equals(world)) UpdateVDListeners.updateForWorld(player);
        }, 1);
    }
}
