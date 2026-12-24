package dev.wyzebb.playerviewdistancecontroller.utility;

import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public final class DynamicModeHandler {

    private DynamicModeHandler() {
        throw new UnsupportedOperationException("Utility class");
    }

    /** @return how many chunks to remove at the server's current MSPT, or that of the current region on Folia */
    public static int calculateReduction() {
        try {
            return plugin.getDynamicModeConfig().getReduction(Bukkit.getAverageTickTime());
        } catch (UnsupportedOperationException e) {
            // Some versions of Folia don't provide this
            return 0;
        }
    }

    /** Applies the current reduction to everyone, telling players whose view distance went down if that is enabled. */
    public static void applyToEveryone() {
        for (final Player player : Bukkit.getOnlinePlayers()) {
            plugin.runForPlayer(player, () -> apply(player));
        }
    }

    /** Applies the current reduction to one player. Must run on the thread that owns them. */
    public static void apply(Player player) {
        final ViewDistanceUtility.ViewDistanceResult result = ViewDistanceUtility.recalculate(player);
        if (result.wasReduced() && result.wasDynamicLimited() && plugin.getPluginConfig().msgOnDynamicMode()) {
            MessageProcessor.processMessage("dynamic-mode-reduced", MessageType.INFO, player);
        }
    }
}
