package me.wyzebb.playerviewdistancecontroller.utility;

import me.wyzebb.playerviewdistancecontroller.data.Storage;
import me.wyzebb.playerviewdistancecontroller.data.ViewDistanceCalculationContext;
import me.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import me.wyzebb.playerviewdistancecontroller.integrations.IntegrationManager;
import me.wyzebb.playerviewdistancecontroller.state.PlayerState;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import static me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/**
 * Manages player data operations including reset and query functionality.
 */
public class PlayerDataManager {

    /**
     * Resets all view distance data for a player to default values.
     * Handles both online and offline players appropriately.
     * 
     * @param player The player whose data should be reset
     */
    public static void resetPlayerData(OfflinePlayer player) {
        plugin.getServer().getPluginManager().callEvent(new me.wyzebb.playerviewdistancecontroller.events.PlayerPreferenceResetEvent(player));
        final String worldId = player.isOnline() ? (plugin.getPluginConfig().isWorldIndependent() ? ((Player) player).getWorld().getUID().toString() : "DEFAULT") : "DEFAULT";
        
        Storage.setChunks(player, worldId, ClampAmountUtility.getMaxPossible());
        Storage.setAdminChunks(player, worldId, 0);
        Storage.setPingMode(player, false);

        if (player.isOnline()) {
            final Player onlinePlayer = (Player) player;
            
            // Clear AFK state and transition to active
            plugin.getStateManager().transitionState(onlinePlayer, PlayerState.ACTIVE);
            
            // Apply view distance reset using factory
            final ViewDistanceCalculationContext ctx = ViewDistanceContextFactory.createResetContext(onlinePlayer);
            ViewDistanceUtility.applyOptimalViewDistance(ctx);
        }
    }

    /**
     * Gets the current effective view distance for a player.
     * Considers permissions, saved data, and override settings.
     * 
     * @param player The player to get view distance for
     * @return The current effective view distance
     */
    public static int getCurrentViewDistance(OfflinePlayer player) {
        final int luckpermsDistance = ClampAmountUtility.clampChunkValue(IntegrationManager.getLuckpermsDistance(player));
        
        final String worldId = player.isOnline() ? (plugin.getPluginConfig().isWorldIndependent() ? ((Player) player).getWorld().getUID().toString() : "DEFAULT") : "DEFAULT";

        final int savedChunks = Storage.getChunks(player, worldId);
        final int adminChunks = Storage.getAdminChunks(player, worldId);

        int finalChunks = Math.min(savedChunks, luckpermsDistance);

        if (adminChunks != 0 && adminChunks != -1) {
            finalChunks = adminChunks;
        }

        return finalChunks;
    }
}
