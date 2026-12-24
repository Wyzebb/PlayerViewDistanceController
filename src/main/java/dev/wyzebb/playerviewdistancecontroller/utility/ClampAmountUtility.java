package dev.wyzebb.playerviewdistancecontroller.utility;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public final class ClampAmountUtility {
    private static final int MAX_POSSIBLE = 32;
    private static final int MIN_POSSIBLE = 2;

    private ClampAmountUtility() {
        throw new UnsupportedOperationException("Utility class");
    }

    /** @return the largest distance the server supports */
    public static int getMaxPossible() {
        return MAX_POSSIBLE;
    }

    /** @return the smallest distance the server supports */
    public static int getMinPossible() {
        return MIN_POSSIBLE;
    }

    /** Limits a distance to the configured range, and to what the server supports. */
    public static int clampChunkValue(int amount) {
        amount = Math.min(plugin.getPluginConfig().getMaxDistance(), amount);
        amount = Math.max(plugin.getPluginConfig().getMinDistance(), amount);

        return Math.max(MIN_POSSIBLE, Math.min(MAX_POSSIBLE, amount));
    }
}
