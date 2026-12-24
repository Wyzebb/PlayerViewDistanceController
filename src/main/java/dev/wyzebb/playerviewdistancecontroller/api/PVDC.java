package dev.wyzebb.playerviewdistancecontroller.api;

import dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController;
import dev.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import dev.wyzebb.playerviewdistancecontroller.events.PlayerViewDistanceChangeEvent;
import dev.wyzebb.playerviewdistancecontroller.utility.ViewDistanceUtility;
import org.bukkit.entity.Player;

/** Public entry point for integrations with Player View Distance Controller.
 * Prefer Bukkit events for observing changes; methods here must be called on a player-safe server thread.
 */
public final class PVDC {
    private PVDC() { }

    /**
     * Returns the active plugin instance.
     *
     * @return active plugin instance, or {@code null} before enable
     */
    public static PlayerViewDistanceController getPlugin() { return PlayerViewDistanceController.plugin; }

    /**
     * Returns the distance a player has from saved data and permissions. This excludes the effects of AFK, the
     * client's own setting and performance modes: use {@link Player#getViewDistance()} for the distance in use.
     *
     * @param player online player to query
     * @return distance in chunks
     */
    public static int getViewDistance(Player player) { return ViewDistanceContextFactory.getPreferredDistance(player); }

    /**
     * Recalculates and applies a player's view distance from their current settings.
     * This may fire {@link PlayerViewDistanceChangeEvent}.
     * Call on the player's owning server thread.
     *
     * @param player online player to update
     * @return the applied distance and what limited it
     */
    public static ViewDistanceUtility.ViewDistanceResult recalculate(Player player) {
        return ViewDistanceUtility.recalculate(player);
    }
}
