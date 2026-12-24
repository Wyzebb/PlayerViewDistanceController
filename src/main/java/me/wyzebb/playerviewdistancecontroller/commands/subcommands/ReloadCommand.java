package me.wyzebb.playerviewdistancecontroller.commands.subcommands;

import me.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import me.wyzebb.playerviewdistancecontroller.lang.MessageType;
import org.bukkit.command.CommandSender;

import java.util.logging.Level;

import static me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class ReloadCommand extends SubCommand {
    private static final String PERMISSION = "pvdc.reload";

    @Override
    public String getName() {
        return "reload";
    }

    @Override
    public String getSyntax() {
        return "/pvdc reload";
    }

    @Override
    public boolean isVisibleTo(CommandSender commandSender) {
        return hasPermission(commandSender, PERMISSION);
    }

    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        if (args.length != 1) {
            sendError(commandSender, "incorrect-args");
            return;
        }
        if (!checkPermission(commandSender, PERMISSION)) return;

        try {
            plugin.reloadPluginConfiguration();
            MessageProcessor.processMessage("reload", MessageType.SUCCESS, commandSender);
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not reload PVDC", e);
            sendError(commandSender, "reload-failed");
        }
    }
}
