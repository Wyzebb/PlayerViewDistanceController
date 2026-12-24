package dev.wyzebb.playerviewdistancecontroller.integrations;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import dev.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import dev.wyzebb.playerviewdistancecontroller.state.PlayerState;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Placeholders for a player's view distance and AFK state, which are empty if that player isn't online. */
class PlaceholderAPIExpansion extends PlaceholderExpansion {
    @Override
    public @NotNull String getIdentifier() {
        return "pvdc";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Wyzebb";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    /** Keeps the expansion registered when PlaceholderAPI is reloaded. */
    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer requester, @NotNull String params) {
        final String[] parts = params.split("_", 2);
        final Player target;
        if (parts.length == 2) {
            target = Bukkit.getPlayerExact(parts[1]);
        } else {
            target = requester != null ? requester.getPlayer() : null;
        }

        return switch (parts[0].toLowerCase(Locale.ROOT)) {
            case "chunks" -> target == null ? "" : String.valueOf(ViewDistanceContextFactory.getPreferredDistance(target));
            case "afk" -> target == null ? "" : isAfk(target) ? "AFK" : "Not AFK";
            default -> null;
        };
    }

    private static boolean isAfk(Player player) {
        return plugin.getStateManager().getPlayerState(player.getUniqueId()) == PlayerState.AFK;
    }
}
