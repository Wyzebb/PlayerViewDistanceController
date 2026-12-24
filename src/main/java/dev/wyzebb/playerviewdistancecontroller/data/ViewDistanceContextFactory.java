package dev.wyzebb.playerviewdistancecontroller.data;

import dev.wyzebb.playerviewdistancecontroller.integrations.IntegrationManager;
import dev.wyzebb.playerviewdistancecontroller.state.PlayerState;
import dev.wyzebb.playerviewdistancecontroller.utility.ClampAmountUtility;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Creates calculation contexts from a player's current settings. */
public final class ViewDistanceContextFactory {

    private ViewDistanceContextFactory() {
        throw new UnsupportedOperationException("Utility class");
    }

    /** Creates a context from the player's current settings. */
    public static ViewDistanceCalculationContext createStandardContext(Player player) {
        return createCustomContext(player).build();
    }

    /** Creates a builder filled in with the player's current settings, for changing some of them. */
    public static ViewDistanceCalculationContext.Builder createCustomContext(Player player) {
        final String world = Storage.getWorldKey(player);
        final boolean dynamicMode = plugin.isDynamicModeEnabled() && !player.hasPermission("pvdc.dynamic-mode-bypass");
        final boolean pingMode = plugin.isPingModeAvailable() && Storage.isPingMode(player);

        return ViewDistanceCalculationContext.builder(player)
                .withAfk(plugin.getStateManager().getPlayerState(player.getUniqueId()) == PlayerState.AFK)
                .withDefaultDistance(getDefaultDistance(player))
                .withSavedDistance(Storage.getChunks(player, world))
                .withAdminDistance(Storage.getAdminChunks(player, world))
                .withPermissionMaxDistance(getPermissionMaxDistance(player))
                .withClientDistance(plugin.getPluginConfig().useClientViewDistance() ? player.getClientViewDistance() : 0)
                .withDynamicMode(dynamicMode, dynamicMode ? plugin.getDynamicReduction(player) : 0)
                .withPingMode(pingMode, pingMode ? plugin.getPingModeConfig().getReduction(player.getPing()) : 0);
    }

    /** Gets a player's maximum distance from permissions, or the largest allowed if there is no limit. */
    public static int getPermissionMaxDistance(OfflinePlayer player) {
        final Player online = player.getPlayer();
        final int max = online != null && online.hasPermission("pvdc.bypass-maxdistance")
                ? ClampAmountUtility.getMaxPossible()
                : IntegrationManager.getLuckPermsDistance(player);
        return ClampAmountUtility.clampChunkValue(max);
    }

    /**
     * Gets the distance a player has from their saved data and permissions, without the effects of AFK, the client's
     * setting or performance modes. Works for offline players.
     */
    public static int getPreferredDistance(OfflinePlayer player) {
        final String world = Storage.getWorldKey(player);
        return ClampAmountUtility.clampChunkValue(ViewDistanceCalculationContext.builder(player.getPlayer())
                .withDefaultDistance(getDefaultDistance(player))
                .withSavedDistance(Storage.getChunks(player, world))
                .withAdminDistance(Storage.getAdminChunks(player, world))
                .withPermissionMaxDistance(getPermissionMaxDistance(player))
                .build()
                .getPreferredDistance());
    }

    private static int getDefaultDistance(OfflinePlayer player) {
        return ClampAmountUtility.clampChunkValue(IntegrationManager.isBedrockPlayer(player.getUniqueId())
                ? plugin.getPluginConfig().getBedrockDefaultDistance()
                : plugin.getPluginConfig().getDefaultDistance());
    }
}
