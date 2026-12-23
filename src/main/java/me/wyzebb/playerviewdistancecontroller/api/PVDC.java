package me.wyzebb.playerviewdistancecontroller.api;

import me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController;
import me.wyzebb.playerviewdistancecontroller.utility.PlayerDataManager;
import me.wyzebb.playerviewdistancecontroller.utility.ViewDistanceUtility;
import me.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import org.bukkit.entity.Player;

/** Public entry point for integrations with Player View Distance Controller.
 * Prefer Bukkit events for observing changes; methods here must be called on a player-safe server thread.
 */
public final class PVDC {
    private PVDC() { }
    /**
     * Returns the active plugin instance.
     *
     * @return active plugin instance, or {@code null} before enable or after disable
     */
    public static PlayerViewDistanceController getPlugin() { return PlayerViewDistanceController.plugin; }
    /**
     * Returns PVDC's effective distance for a player, based on saved preferences and permissions.
     *
     * @param player player to query
     * @return effective distance in chunks
     */
    public static int getViewDistance(Player player) { return PlayerDataManager.getCurrentViewDistance(player); }
    /**
     * Recalculates and applies a player's effective view distance using the standard context.
     * This changes the player's server view distance and may fire
     * {@link me.wyzebb.playerviewdistancecontroller.events.PlayerViewDistanceChangeEvent}.
     * Call on the player's owning server thread.
     *
     * @param player online player to update
     * @return the calculated result and limiting information
     */
    public static ViewDistanceUtility.ViewDistanceResult recalculate(Player player) {
        return ViewDistanceUtility.applyOptimalViewDistance(ViewDistanceContextFactory.createStandardContext(player));
    }
}
