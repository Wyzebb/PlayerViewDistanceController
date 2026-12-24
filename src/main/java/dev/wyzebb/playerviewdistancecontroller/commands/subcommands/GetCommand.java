package dev.wyzebb.playerviewdistancecontroller.commands.subcommands;

import dev.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class GetCommand extends SubCommand {

    @Override
    public String getName() {
        return "get";
    }

    @Override
    public String getSyntax() {
        return "/pvdc get [player]";
    }

    @Override
    public boolean isVisibleTo(CommandSender commandSender) {
        return hasAnyPermission(commandSender, "pvdc.get-self", "pvdc.get-others");
    }

    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        if (args.length > 2 || (args.length == 1 && !(commandSender instanceof Player))) {
            sendError(commandSender, "incorrect-args");
            return;
        }

        if (args.length == 1) {
            sendSelf((Player) commandSender);
        } else if (args[1].equals(EVERYONE)) {
            if (!checkPermission(commandSender, "pvdc.get-others")) return;
            for (final Player online : Bukkit.getOnlinePlayers()) sendOther(commandSender, online);
        } else if (args[1].equalsIgnoreCase(commandSender.getName()) && commandSender instanceof Player player) {
            sendSelf(player);
        } else {
            if (!checkPermission(commandSender, "pvdc.get-others")) return;
            final OfflinePlayer target = findPlayer(commandSender, args[1]);
            if (target != null) sendOther(commandSender, target);
        }
    }

    private static void sendSelf(Player player) {
        if (!checkPermission(player, "pvdc.get-self")) return;
        MessageProcessor.processMessage("self-view-distance-get", MessageType.INFO, player,
                "chunks", ViewDistanceContextFactory.getPreferredDistance(player));
    }

    private static void sendOther(CommandSender commandSender, OfflinePlayer target) {
        MessageProcessor.processMessage("view-distance-get", MessageType.INFO, commandSender,
                "chunks", ViewDistanceContextFactory.getPreferredDistance(target), "target-player", getName(target));
    }
}
