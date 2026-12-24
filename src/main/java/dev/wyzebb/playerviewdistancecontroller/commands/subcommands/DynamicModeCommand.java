package dev.wyzebb.playerviewdistancecontroller.commands.subcommands;

import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class DynamicModeCommand extends SubCommand {
    private static final String PERMISSION = "pvdc.dynamic-mode-set";

    @Override
    public String getName() {
        return "dynamic";
    }

    @Override
    public String getSyntax() {
        return "/pvdc dynamic [on/off/info]";
    }

    @Override
    public boolean isVisibleTo(CommandSender commandSender) {
        return hasPermission(commandSender, PERMISSION);
    }

    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        if (args.length > 2) {
            sendError(commandSender, "incorrect-args");
            return;
        }
        if (!checkPermission(commandSender, PERMISSION)) return;

        if (args.length == 1) {
            setDynamicMode(commandSender, !plugin.isDynamicModeEnabled());
            return;
        }

        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "on" -> setDynamicMode(commandSender, true);
            case "off" -> setDynamicMode(commandSender, false);
            case "info" -> MessageProcessor.processMessage("dynamic-info", MessageType.INFO, commandSender,
                    "mode", MessageProcessor.getModeText(plugin.isDynamicModeEnabled()));
            default -> sendError(commandSender, "incorrect-args");
        }
    }

    private static void setDynamicMode(CommandSender commandSender, boolean enabled) {
        if (enabled && !plugin.getDynamicModeConfig().hasThresholds()) {
            sendError(commandSender, "no-keys-dynamic");
            return;
        }

        plugin.setDynamicMode(enabled);

        final String mode = MessageProcessor.getModeText(enabled);
        for (final Player player : Bukkit.getOnlinePlayers()) {
            MessageProcessor.processMessage("dynamic-mode-change", MessageType.SUCCESS, player, "mode", mode);
        }
        if (!(commandSender instanceof Player)) {
            MessageProcessor.processMessage("dynamic-mode-change", MessageType.SUCCESS, commandSender, "mode", mode);
        }
    }
}
