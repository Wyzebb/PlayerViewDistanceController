package dev.wyzebb.playerviewdistancecontroller.utility;

import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.events.PlayerPingModeChangeEvent;
import dev.wyzebb.playerviewdistancecontroller.events.PlayerPreferenceResetEvent;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Changes saved player data and applies the result to online players. Used by both the commands and the menus. */
public final class PlayerDataManager {

    private PlayerDataManager() {
        throw new UnsupportedOperationException("Utility class");
    }

    /** Maxes a player's saved view distance in every world, removes any set by an admin and turns ping mode off. */
    public static void resetPlayerData(OfflinePlayer player) {
        final Player online = player.getPlayer();
        final boolean hadPingMode = Storage.isPingMode(player);

        Storage.reset(player, ClampAmountUtility.getMaxPossible());
        if (online == null) {
            plugin.getServer().getPluginManager().callEvent(new PlayerPreferenceResetEvent(player));
            return;
        }

        plugin.runForPlayer(online, () -> {
            plugin.getServer().getPluginManager().callEvent(new PlayerPreferenceResetEvent(online));
            if (hadPingMode) plugin.getServer().getPluginManager().callEvent(new PlayerPingModeChangeEvent(online, false));
            ViewDistanceUtility.recalculate(online);
        });
    }

    /** Turns ping mode on or off for an online player. */
    public static void setPingMode(Player player, boolean pingMode) {
        final boolean changed = Storage.isPingMode(player) != pingMode;
        Storage.setPingMode(player, pingMode);

        plugin.runForPlayer(player, () -> {
            if (changed) plugin.getServer().getPluginManager().callEvent(new PlayerPingModeChangeEvent(player, pingMode));
            ViewDistanceUtility.recalculate(player);
        });
    }
}
