package me.wyzebb.playerviewdistancecontroller.utility;

import me.wyzebb.playerviewdistancecontroller.data.Storage;
import me.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import me.wyzebb.playerviewdistancecontroller.lang.MessageType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import static me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public final class PingModeHandler {

    private PingModeHandler() {
        throw new UnsupportedOperationException("Utility class");
    }

    /** Updates everyone who has ping mode on, telling them if their view distance went down. */
    public static void optimisePingPerPlayer() {
        for (final Player player : Bukkit.getOnlinePlayers()) {
            if (!Storage.isPingMode(player)) continue;

            plugin.runForPlayer(player, () -> {
                final ViewDistanceUtility.ViewDistanceResult result = ViewDistanceUtility.recalculate(player);
                if (result.wasReduced() && result.wasPingLimited()) {
                    MessageProcessor.processMessage("ping-optimised", MessageType.INFO, player);
                }
            });
        }
    }
}
