package dev.wyzebb.playerviewdistancecontroller.commands.subcommands;

import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import dev.wyzebb.playerviewdistancecontroller.models.WorldDataRow;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class DatabaseCommand extends SubCommand {
    private static final String PERMISSION = "pvdc.db-view";

    @Override
    public String getName() {
        return "db";
    }

    @Override
    public String getSyntax() {
        return "/pvdc db [player]";
    }

    @Override
    public boolean isVisibleTo(CommandSender commandSender) {
        return hasPermission(commandSender, PERMISSION);
    }

    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        if (args.length > 2 || (args.length == 1 && !(commandSender instanceof Player))) {
            sendError(commandSender, "incorrect-args");
            return;
        }
        if (!checkPermission(commandSender, PERMISSION)) return;

        if (args.length == 1) {
            sendRows(commandSender, (Player) commandSender);
        } else if (args[1].equals(EVERYONE)) {
            for (final Player online : Bukkit.getOnlinePlayers()) sendRows(commandSender, online);
        } else {
            final OfflinePlayer target = findPlayer(commandSender, args[1]);
            if (target != null) sendRows(commandSender, target);
        }
    }

    private static void sendRows(CommandSender commandSender, OfflinePlayer target) {
        final List<WorldDataRow> rows;
        try {
            rows = Storage.getRows(target);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not load data for " + getName(target), e);
            commandSender.sendMessage("§cThe database could not be read. Check the console for details!");
            return;
        }

        if (rows.isEmpty()) {
            MessageProcessor.processMessage("db-empty", MessageType.INFO, commandSender, "target-player", getName(target));
            return;
        }

        MessageProcessor.processMessage("db-header", MessageType.INFO, commandSender, "target-player", getName(target));
        for (final WorldDataRow row : rows) {
            commandSender.sendMessage("§a" + getWorldName(row.world()) + ": §fvd " + row.vd() + ", vd_admin " + row.vdAdmin()
                    + " §7(created " + row.createdAt() + ", updated " + row.updatedAt() + ")");
        }
    }

    private static String getWorldName(String key) {
        if (key.equals(Storage.DEFAULT_WORLD)) return key;
        try {
            final World world = Bukkit.getWorld(UUID.fromString(key));
            return world != null ? world.getName() : key;
        } catch (IllegalArgumentException e) {
            return key;
        }
    }
}
