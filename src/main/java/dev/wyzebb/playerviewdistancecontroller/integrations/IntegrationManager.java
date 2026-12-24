package dev.wyzebb.playerviewdistancecontroller.integrations;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.UUID;
import java.util.logging.Level;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/**
 * Finds optional plugins when PVDC starts. Classes that use another plugin's API are only touched here once that
 * plugin is known to be enabled, because loading them without it fails.
 */
public final class IntegrationManager {
    private static final int NO_LIMIT = 32;

    private static LuckPermsHook luckPerms;
    private static boolean geyser;
    private static boolean floodgate;

    private IntegrationManager() {
        throw new UnsupportedOperationException("Utility class");
    }

    public static void enable() {
        geyser = isEnabled("Geyser-Spigot");
        floodgate = isEnabled("floodgate");

        if (isEnabled("LuckPerms")) {
            hook("LuckPerms", () -> luckPerms = LuckPermsHook.create());
        } else {
            plugin.getLogger().info("LuckPerms is not running on this server: it is optional, but recommended!");
        }

        if (isEnabled("PlaceholderAPI")) {
            hook("PlaceholderAPI", () -> new PlaceholderAPIExpansion().register());
        }
    }

    private static boolean isEnabled(String name) {
        return Bukkit.getPluginManager().isPluginEnabled(name);
    }

    private static void hook(String name, Runnable action) {
        try {
            action.run();
            plugin.getLogger().info("Enabled " + name + " hook");
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.WARNING, "Could not hook into " + name, e);
        }
    }

    public static boolean isBedrockPlayer(UUID playerId) {
        // Floodgate gives Bedrock players a UUID whose first half is zero, even when Geyser is on another server
        if (floodgate && playerId.getMostSignificantBits() == 0) return true;
        if (!geyser) return false;

        try {
            return GeyserHook.isBedrockPlayer(playerId);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** @return the maximum distance from pvdc.maxdistance permissions, or 32 if there is none */
    public static int getLuckPermsDistance(OfflinePlayer player) {
        if (luckPerms == null) return NO_LIMIT;

        try {
            final int distance = luckPerms.getMaxDistance(player);
            return distance > 0 ? distance : NO_LIMIT;
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Could not get the LuckPerms maximum distance of " + player.getName(), e);
            return NO_LIMIT;
        }
    }
}
