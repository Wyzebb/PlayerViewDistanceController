package dev.wyzebb.playerviewdistancecontroller.utility;

import dev.wyzebb.playerviewdistancecontroller.data.ViewDistanceCalculationContext;
import dev.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import dev.wyzebb.playerviewdistancecontroller.events.PlayerViewDistanceChangeEvent;
import org.bukkit.entity.Player;

import java.util.logging.Level;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Calculates and applies view distances. Nothing here changes saved data or sends messages. */
public final class ViewDistanceUtility {
    // Older versions of Paper always send at least 2 chunks, which is only known once it has been tried
    private static volatile boolean canSendNothing = true;

    private ViewDistanceUtility() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * The outcome of applying a view distance.
     *
     * @param viewDistance distance that was applied, in chunks, or 0 for an AFK player who isn't sent any
     * @param previousViewDistance distance before it was applied, in chunks
     * @param wasPermissionLimited whether the player's saved or default distance was above their permission maximum
     * @param wasClientLimited whether the client's own setting lowered the distance
     * @param wasDynamicLimited whether dynamic mode lowered the distance
     * @param wasPingLimited whether ping mode lowered the distance
     * @param wasAfkLimited whether being AFK lowered the distance
     */
    public record ViewDistanceResult(int viewDistance, int previousViewDistance, boolean wasPermissionLimited,
                                     boolean wasClientLimited, boolean wasDynamicLimited, boolean wasPingLimited,
                                     boolean wasAfkLimited) {
        /** @return whether the player's distance went down */
        public boolean wasReduced() {
            return viewDistance < previousViewDistance;
        }

        /** @return whether the player's distance is different to before */
        public boolean wasChanged() {
            return viewDistance != previousViewDistance;
        }
    }

    /** Recalculates and applies a player's view distance from their current settings. */
    public static ViewDistanceResult recalculate(Player player) {
        return applyOptimalViewDistance(ViewDistanceContextFactory.createStandardContext(player));
    }

    /** Calculates and applies a view distance. Must run on the thread that owns the player. */
    public static ViewDistanceResult applyOptimalViewDistance(ViewDistanceCalculationContext context) {
        final int preferred = context.getPreferredDistance();
        final boolean permissionLimited = context.getAdminDistance() <= 0
                && preferred < (context.getSavedDistance() > 0 ? context.getSavedDistance() : context.getDefaultDistance());

        int distance = preferred;

        final int beforeClient = distance;
        if (context.getClientDistance() > 0) distance = Math.min(distance, context.getClientDistance());
        final boolean clientLimited = distance < beforeClient;

        final int beforeDynamic = distance;
        if (context.isDynamicMode()) distance = plugin.getDynamicModeConfig().apply(distance, context.getDynamicReduction());
        final boolean dynamicLimited = distance < beforeDynamic;

        final int beforePing = distance;
        if (context.isPingMode()) distance = plugin.getPingModeConfig().apply(distance, context.getPingReduction());
        final boolean pingLimited = distance < beforePing;

        distance = ClampAmountUtility.clampChunkValue(distance);

        final int beforeAfk = distance;
        final boolean isVoid = context.isAfk() && plugin.getPluginConfig().isVoidAfkEnabled() && stopSendingChunks(context.getPlayer());
        if (isVoid) {
            distance = 0;
        } else if (context.isAfk()) {
            distance = Math.min(distance, ClampAmountUtility.clampChunkValue(plugin.getPluginConfig().getAfkChunks()));
        }

        final int previous = apply(context.getPlayer(), isVoid ? ClampAmountUtility.getMinPossible() : distance, isVoid);
        return new ViewDistanceResult(distance, previous, permissionLimited, clientLimited, dynamicLimited, pingLimited,
                distance < beforeAfk);
    }

    /**
     * Stops sending chunks to a player. This is separate from their view distance, because the server can't load less
     * than 2 chunks around a player.
     *
     * @return whether this version of the server supports it
     */
    private static boolean stopSendingChunks(Player player) {
        if (!canSendNothing) return false;
        try {
            player.setSendViewDistance(0);
            return true;
        } catch (IllegalArgumentException | UnsupportedOperationException e) {
            canSendNothing = false;
            plugin.getLogger().warning("afk-void-world doesn't work on this version of the server, so afk-chunks will be used instead");
            return false;
        }
    }

    /**
     * Applies a distance to a player and returns the distance they had before.
     *
     * @param sendNothing whether the player isn't being sent any chunks, which must not be undone
     */
    private static int apply(Player player, int distance, boolean sendNothing) {
        final int previous = player.getViewDistance();
        try {
            player.setViewDistance(distance);
            if (!sendNothing && player.getSendViewDistance() == 0) {
                // Go back to sending every chunk that is loaded
                player.setSendViewDistance(-1);
            }
            if (plugin.getPluginConfig().isSyncSimulationDistanceEnabled()) {
                player.setSimulationDistance(distance);
            }
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to set the view distance of " + player.getName() + " to " + distance, e);
            return previous;
        }

        if (previous != distance) {
            plugin.getServer().getPluginManager().callEvent(new PlayerViewDistanceChangeEvent(player, previous, distance));
        }
        return previous;
    }
}
