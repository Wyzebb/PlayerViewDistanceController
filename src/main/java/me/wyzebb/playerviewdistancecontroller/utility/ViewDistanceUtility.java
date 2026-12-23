package me.wyzebb.playerviewdistancecontroller.utility;

import me.wyzebb.playerviewdistancecontroller.data.Storage;
import me.wyzebb.playerviewdistancecontroller.data.ViewDistanceCalculationContext;
import me.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import me.wyzebb.playerviewdistancecontroller.lang.MessageType;
import org.bukkit.entity.Player;

import static me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/**
 * Utility class for managing player view distances.
 * Provides centralized view distance calculation and application logic.
 */
public class ViewDistanceUtility {

    /**
         * Result container for view distance operations
         */
        public record ViewDistanceResult(int viewDistance, int simulationDistance, boolean wasOptimized,
                                         boolean wasClientLimited, boolean wasPermissionLimited, boolean wasAfkLimited) {
        /**
         * Creates a result describing an applied view distance calculation.
         *
         * @param viewDistance         parameter used by this operation
         * @param simulationDistance   parameter used by this operation
         * @param wasOptimized         parameter used by this operation
         * @param wasClientLimited     parameter used by this operation
         * @param wasPermissionLimited parameter used by this operation
         * @param wasAfkLimited        parameter used by this operation
         */
        public ViewDistanceResult {
        }
            /**
            * Returns the getViewDistance value.
            */
            @Override
            public int viewDistance() {
                return viewDistance;
            }
            /**
            * Returns the getSimulationDistance value.
            *
            * @return the result of this operation
            */
            @Override
            public int simulationDistance() {
                return simulationDistance;
            }
            /**
            * Returns the wasOptimized value.
            *
            * @return the result of this operation
            */
            @Override
            public boolean wasOptimized() {
                return wasOptimized;
            }
            /**
            * Returns the wasClientLimited value.
            *
            * @return the result of this operation
            */
            @Override
            public boolean wasClientLimited() {
                return wasClientLimited;
            }
            /**
            * Returns the wasPermissionLimited value.
            *
            * @return the result of this operation
            */
            @Override
            public boolean wasPermissionLimited() {
                return wasPermissionLimited;
            }
            /**
            * Returns the wasAfkLimited value.
            *
            * @return the result of this operation
            */
            @Override
            public boolean wasAfkLimited() {
                return wasAfkLimited;
            }
        }
    
    /**
     * Comprehensive view distance calculation using context object
     */
    public static ViewDistanceResult calculateAndApplyViewDistance(ViewDistanceCalculationContext context) {
        Player player = context.getPlayer();
        
        // Check if player should use AFK view distance
        if (context.getPlayerState().shouldUseAfkViewDistance()) {
            int afkDistance = calculateAfkViewDistance();
            
            applyViewDistanceToPlayer(player, afkDistance);
            return new ViewDistanceResult(afkDistance, 
                calculateSimulationDistance(afkDistance),
                false, false, false, true);
        }
        
        // Get effective base distance from context
        int baseViewDistance = context.getEffectiveBaseDistance();
        
        // Get permission max distance from context
        int permissionMaxDistance = context.getPermissionMaxDistance();
        
        // Apply permission limit to base distance
        int effectiveDistance = Math.min(baseViewDistance, permissionMaxDistance);
        boolean wasPermissionLimited = effectiveDistance < baseViewDistance;
        
        // Apply client preference if enabled
        boolean wasClientLimited = false;
        if (isClientOptimizationEnabled()) {
            int clientViewDistance = context.getClientPreferredDistance();
            
            if (clientViewDistance > 0) {
                // Cap client preference by permission limit
                int cappedClientDistance = Math.min(clientViewDistance, permissionMaxDistance);
                
                if (cappedClientDistance < clientViewDistance) {
                    plugin.getLogger().fine("Client requested " + clientViewDistance + 
                                          " chunks but limited to " + permissionMaxDistance + " by permissions");
                }
                
                // Apply client preference (most restrictive wins)
                int beforeClientLimit = effectiveDistance;
                effectiveDistance = Math.min(effectiveDistance, cappedClientDistance);
                wasClientLimited = effectiveDistance < beforeClientLimit;
            }
        }
        
        // Apply dynamic mode reduction
        if (context.isDynamicModeEnabled()) {
            effectiveDistance -= context.getDynamicReduction();
        }
        
        // Clamp to valid range
        int finalDistance = ClampAmountUtility.clampChunkValue(effectiveDistance);
        
        // Apply to player
        applyViewDistanceToPlayer(player, finalDistance);
        
        boolean wasOptimized = finalDistance < baseViewDistance;
        return new ViewDistanceResult(finalDistance, calculateSimulationDistance(finalDistance),
                                    wasOptimized, wasClientLimited, wasPermissionLimited, false);
    }
    
    /**
     * Main method for applying view distance using context with messaging support
     */
    public static ViewDistanceResult applyOptimalViewDistance(ViewDistanceCalculationContext context) {
        ViewDistanceResult result = calculateAndApplyViewDistance(context);
        
        updatePlayerData(context);
        processMessaging(context, result);
        
        if (context.isPingModeEnabled()) {
            PingModeHandler.optimisePing(context.getPlayer());
        }
        
        return result;
    }
    
    
    /**
     * Calculates AFK view distance based on configuration
     */
    private static int calculateAfkViewDistance() {
        if (plugin.getPluginConfig().isVoidAfkEnabled()) {
            return 0;
        } else {
            return ClampAmountUtility.clampChunkValue(plugin.getPluginConfig().getAfkChunks());
        }
    }
    
    /**
     * Applies view distance to the player
     */
    private static void applyViewDistanceToPlayer(Player player, int viewDistance) {
        try {
            int previousDistance = player.getViewDistance();
            player.setViewDistance(viewDistance);
            
            // Apply simulation distance if sync is enabled
            if (isSimulationSyncEnabled()) {
                player.setSimulationDistance(calculateSimulationDistance(viewDistance));
            }
            if (previousDistance != viewDistance) {
                plugin.getServer().getPluginManager().callEvent(new me.wyzebb.playerviewdistancecontroller.events.PlayerViewDistanceChangeEvent(player, previousDistance, viewDistance));
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to apply view distance for player " + player.getName() + 
                ": " + e.getMessage());
        }
    }
    
    /**
     * Calculates appropriate simulation distance based on configuration
     */
    private static int calculateSimulationDistance(int optimalViewDistance) {
        if (!isSimulationSyncEnabled()) {
            return 0;
        }
        
        // Use optimal view distance for simulation distance when syncing
        return optimalViewDistance;
    }
    
    /**
     * Checks if client view distance optimization is enabled
     */
    private static boolean isClientOptimizationEnabled() {
        return plugin.getPluginConfig().useClientViewDistance();
    }
    
    /**
     * Checks if simulation distance sync is enabled
     */
    private static boolean isSimulationSyncEnabled() {
        return plugin.getPluginConfig().isSyncSimulationDistanceEnabled();
    }
    
    /**
     * Processes appropriate messaging based on context and result
     */
    private static void processMessaging(ViewDistanceCalculationContext context, ViewDistanceResult result) {
        // Skip all messaging if explicitly disabled
        if (context.shouldSendNoMessages()) {
            return;
        }
        
        Player player = context.getPlayer();
        int appliedDistance = result.viewDistance();
        int permissionMaxDistance = context.getPermissionMaxDistance();
        boolean wasPermissionLimited = result.wasPermissionLimited();
        
        // Handle world change messaging
        if (context.isWorldChange() && wasPermissionLimited) {
            MessageProcessor.processMessage("not-max", MessageType.INFO, appliedDistance, permissionMaxDistance, player);
            return;
        }
        
        // Handle LuckPerms event messaging
        if (context.isLuckPermsEvent()) {
            if (context.isWorldChange()) {
                if (plugin.getPluginConfig().msgOnWorldChange()) {
                    MessageProcessor.processMessage("target-view-distance-change", MessageType.INFO, appliedDistance, player);
                }
            } else {
                MessageProcessor.processMessage("target-view-distance-change", MessageType.INFO, appliedDistance, player);
            }
            return;
        }

        if (context.isSelfChange()) {
            MessageProcessor.processMessage("self-view-distance-change", MessageType.SUCCESS, appliedDistance, player);
        }
        
        // Handle join messaging
        if (context.isJoin() && !context.isLuckPermsEvent() && !context.shouldSendNoMessages()) {
            handleJoinMessaging(context, appliedDistance, permissionMaxDistance, wasPermissionLimited, player);
        }
    }
    
    /**
     * Handles the join messaging logic
     */
    private static void handleJoinMessaging(
            ViewDistanceCalculationContext context,
            int appliedDistance, int permissionMaxDistance, boolean wasPermissionLimited, Player player
    ) {
        // Check if join messages are enabled and not in AFK-on-join mode
        if (!plugin.getPluginConfig().msgOnJoin() ||
            plugin.getPluginConfig().isAfkOnJoinEnabled()) {
            return;
        }
        
        boolean isBedrockPlayer = context.isBedrockPlayer();
        int maxDistance = plugin.getPluginConfig().getMaxDistance();
        int defaultDistance = plugin.getPluginConfig().getDefaultDistance();
        int bedrockDefaultDistance = plugin.getPluginConfig().getBedrockDefaultDistance();
        
        // Check if we should show the "max join message"
        if (plugin.getPluginConfig().msgOnJoinMax()) {
            // Player is at maximum possible distance
            if (appliedDistance == maxDistance || 
                (appliedDistance == defaultDistance && !isBedrockPlayer) ||
                (appliedDistance == bedrockDefaultDistance && isBedrockPlayer) ||
                appliedDistance == ClampAmountUtility.getMaxPossible()) {
                
                MessageProcessor.processMessage("join", MessageType.INFO, appliedDistance, player);
                return;
            }
            
            // Player's distance was limited, check if we should show "not-max" message
            if (plugin.getPluginConfig().msgOnJoinMaxView() && wasPermissionLimited) {
                MessageProcessor.processMessage("not-max", MessageType.INFO, appliedDistance, permissionMaxDistance, player);
                return;
            }
            
            // Default join message
            MessageProcessor.processMessage("join", MessageType.INFO, appliedDistance, player);
            return;
        }
        
        // Not showing max join messages, but check for "not-max" message
        if (plugin.getPluginConfig().msgOnJoinMaxView() && wasPermissionLimited) {
            MessageProcessor.processMessage("not-max", MessageType.INFO, appliedDistance, permissionMaxDistance, player);
            return;
        }
        
        // Default join message
        MessageProcessor.processMessage("join", MessageType.INFO, appliedDistance, player);
    }
    
    private static void updatePlayerData(ViewDistanceCalculationContext context) {
        if (!context.isLuckPermsEvent()) {
            final Player player = context.getPlayer();
            Storage.setChunks(player, (plugin.getPluginConfig().isWorldIndependent() ? player.getWorld().getUID().toString() : "DEFAULT"), context.getSavedViewDistance());
            Storage.setAdminChunks(player, (plugin.getPluginConfig().isWorldIndependent() ? player.getWorld().getUID().toString() : "DEFAULT"), context.getSavedOthersDistance());
            Storage.setPingMode(player, context.isPingModeEnabled());
        }
    }
}
