package dev.wyzebb.playerviewdistancecontroller.commands.subcommands;

import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import dev.wyzebb.playerviewdistancecontroller.utility.ClampAmountUtility;
import dev.wyzebb.playerviewdistancecontroller.utility.ViewDistanceUtility;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class SetCommand extends SubCommand {

    @Override
    public String getName() {
        return "set";
    }

    @Override
    public String getSyntax() {
        return "/pvdc set <chunks> [player]";
    }

    @Override
    public boolean isVisibleTo(CommandSender commandSender) {
        return hasAnyPermission(commandSender, "pvdc.set-self", "pvdc.set-others");
    }

    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        if (args.length < 2 || args.length > 3) {
            sendError(commandSender, "incorrect-args");
            return;
        }

        final int amount;
        try {
            amount = ClampAmountUtility.clampChunkValue(Integer.parseInt(args[1]));
        } catch (NumberFormatException e) {
            sendError(commandSender, "incorrect-args");
            return;
        }

        if (args.length == 2 || args[2].equalsIgnoreCase(commandSender.getName())) {
            setSelf(commandSender, amount);
            return;
        }
        if (!checkPermission(commandSender, "pvdc.set-others")) return;

        if (args[2].equals(EVERYONE)) {
            for (final Player target : Bukkit.getOnlinePlayers()) setOnline(target, amount);
            MessageProcessor.processMessage("all-online-change", MessageType.SUCCESS, commandSender, "chunks", amount);
            return;
        }

        final OfflinePlayer target = findPlayer(commandSender, args[2]);
        if (target == null) return;

        final Player online = target.getPlayer();
        if (online != null) {
            setOnline(online, amount);
        } else if (plugin.getPluginConfig().isWorldIndependent()) {
            // There is no way to know which world to change for an offline player
            sendError(commandSender, "not-offline-cmd");
            return;
        } else {
            Storage.setAdminChunks(target, Storage.DEFAULT_WORLD, amount);
        }
        MessageProcessor.processMessage("sender-view-distance-change", MessageType.SUCCESS, commandSender,
                "chunks", amount, "target-player", getName(target));
    }

    /** Sets the sender's own preference, which must be within their permission maximum. */
    public static void setSelf(CommandSender commandSender, int amount) {
        if (!(commandSender instanceof Player player)) {
            sendError(commandSender, "not-player");
            return;
        }
        if (!checkPermission(player, "pvdc.set-self")) return;

        final int permissionMax = ViewDistanceContextFactory.getPermissionMaxDistance(player);
        if (amount > permissionMax) {
            MessageProcessor.processMessage("chunks-too-high", MessageType.ERROR, player, "chunks", permissionMax);
            return;
        }

        final String world = Storage.getWorldKey(player);
        Storage.setChunks(player, world, amount);
        ViewDistanceUtility.recalculate(player);

        final int adminDistance = Storage.getAdminChunks(player, world);
        if (adminDistance > 0) {
            MessageProcessor.processMessage("self-view-distance-overridden", MessageType.INFO, player,
                    "chunks", amount, "override", adminDistance);
        } else {
            MessageProcessor.processMessage("self-view-distance-change", MessageType.SUCCESS, player, "chunks", amount);
        }
    }

    private static void setOnline(Player target, int amount) {
        plugin.runForPlayer(target, () -> {
            Storage.setAdminChunks(target, Storage.getWorldKey(target), amount);
            ViewDistanceUtility.recalculate(target);
            MessageProcessor.processMessage("target-view-distance-change", MessageType.SUCCESS, target, "chunks", amount);
        });
    }
}
