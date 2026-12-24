package dev.wyzebb.playerviewdistancecontroller.commands.subcommands;

import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

public abstract class SubCommand {
    /** Used in place of a player's name to mean everyone who is online. */
    public static final String EVERYONE = "*";

    public abstract void performCommand(CommandSender commandSender, String[] args);
    public abstract String getName();
    public abstract String getSyntax();

    /** @return whether to show this command to a sender in help and tab completion */
    public abstract boolean isVisibleTo(CommandSender commandSender);

    public String getDescription() {
        return MessageProcessor.getText(getName() + "-cmd-description");
    }

    protected static boolean hasPermission(CommandSender commandSender, String permission) {
        return commandSender instanceof ConsoleCommandSender || commandSender.hasPermission(permission);
    }

    protected static boolean hasAnyPermission(CommandSender commandSender, String... permissions) {
        for (final String permission : permissions) {
            if (hasPermission(commandSender, permission)) return true;
        }
        return false;
    }

    /** Checks a permission, telling the sender if they don't have it. */
    protected static boolean checkPermission(CommandSender commandSender, String permission) {
        if (hasPermission(commandSender, permission)) return true;
        sendError(commandSender, "no-permission");
        return false;
    }

    protected static void sendError(CommandSender commandSender, String key) {
        MessageProcessor.processMessage(key, MessageType.ERROR, commandSender);
    }

    protected static boolean isSelf(CommandSender commandSender, OfflinePlayer target) {
        return commandSender instanceof Player player && player.getUniqueId().equals(target.getUniqueId());
    }

    /** Finds a player who is online or has joined before, telling the sender if there isn't one. */
    protected static OfflinePlayer findPlayer(CommandSender commandSender, String name) {
        final Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;

        OfflinePlayer player = Bukkit.getOfflinePlayerIfCached(name);
        if (player == null) player = Bukkit.getOfflinePlayer(name);
        if (player.hasPlayedBefore() || Storage.isKnown(player.getUniqueId())) return player;

        MessageProcessor.processMessage("player-not-found", MessageType.ERROR, commandSender, "target-player", name);
        return null;
    }

    /** Gets a player's name, which isn't always known for offline players. */
    protected static String getName(OfflinePlayer player) {
        return player.getName() != null ? player.getName() : player.getUniqueId().toString();
    }
}
