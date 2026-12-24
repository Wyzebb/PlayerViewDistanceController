package dev.wyzebb.playerviewdistancecontroller.commands.subcommands;

import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import dev.wyzebb.playerviewdistancecontroller.utility.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ResetCommand extends SubCommand {

    @Override
    public String getName() {
        return "reset";
    }

    @Override
    public String getSyntax() {
        return "/pvdc reset [player]";
    }

    @Override
    public boolean isVisibleTo(CommandSender commandSender) {
        return hasAnyPermission(commandSender, "pvdc.reset-self", "pvdc.reset-others");
    }

    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        if (args.length > 2) {
            sendError(commandSender, "incorrect-args");
        } else if (args.length == 2 && args[1].equals(EVERYONE)) {
            if (!checkPermission(commandSender, "pvdc.reset-others")) return;
            for (final Player online : Bukkit.getOnlinePlayers()) resetOther(commandSender, online);
        } else if (commandSender instanceof Player player && (args.length == 1 || args[1].equalsIgnoreCase(player.getName()))) {
            if (!checkPermission(player, "pvdc.reset-self")) return;
            PlayerDataManager.resetPlayerData(player);
            MessageProcessor.processMessage("self-reset", MessageType.SUCCESS, player);
        } else if (args.length == 1) {
            sendError(commandSender, "not-player");
        } else {
            if (!checkPermission(commandSender, "pvdc.reset-others")) return;
            final OfflinePlayer target = findPlayer(commandSender, args[1]);
            if (target != null) resetOther(commandSender, target);
        }
    }

    private static void resetOther(CommandSender commandSender, OfflinePlayer target) {
        PlayerDataManager.resetPlayerData(target);
        MessageProcessor.processMessage("reset", MessageType.SUCCESS, commandSender, "target-player", getName(target));
    }
}
