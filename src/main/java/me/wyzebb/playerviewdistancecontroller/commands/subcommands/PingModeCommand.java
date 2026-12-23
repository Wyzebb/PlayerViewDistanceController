package me.wyzebb.playerviewdistancecontroller.commands.subcommands;

import me.wyzebb.playerviewdistancecontroller.data.Storage;
import me.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import me.wyzebb.playerviewdistancecontroller.lang.MessageType;
import me.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import me.wyzebb.playerviewdistancecontroller.utility.ViewDistanceUtility;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class PingModeCommand extends SubCommand {

    @Override
    public String getName() {
        return "ping";
    }
    @Override
    public String getDescription() {
        return plugin.getMessagesConfig().getString("ping-cmd-description");
    }
    @Override
    public String getSyntax() {
        return "/pvdc ping [on/off/info] [player]";
    }
    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        if (args.length < 1 || args.length > 3) {
            MessageProcessor.processMessage("incorrect-args", MessageType.ERROR, 0, commandSender);
        } else {
            if (args.length == 1) {
                if (commandSender instanceof Player player) {
                    setSelfPingMode(commandSender, !(Storage.isPingMode(player)));
                } else {
                    MessageProcessor.processMessage("incorrect-args", MessageType.ERROR, 0, commandSender);
                }

            } else if (args.length == 2) {
                if (!(commandSender instanceof Player)) {
                    MessageProcessor.processMessage("not-player", MessageType.ERROR, commandSender);
                    return;
                }

                if (!args[1].equalsIgnoreCase("on") && !args[1].equalsIgnoreCase("off") && !args[1].equalsIgnoreCase("info")) {
                    MessageProcessor.processMessage("incorrect-args", MessageType.ERROR, 0, commandSender);
                    return;
                }

                if (args[1].equalsIgnoreCase("info")) {
                    MessageProcessor.processMessage("ping-info", MessageType.SUCCESS, Storage.isPingMode((Player) commandSender), commandSender);
                    return;
                }

                boolean mode = args[1].equalsIgnoreCase("on");

                setSelfPingMode(commandSender, mode);

            } else {
                String targetName = args[2];
                if (targetName.equals("*")) {
                    if (!args[1].equalsIgnoreCase("on") && !args[1].equalsIgnoreCase("off") && !args[1].equalsIgnoreCase("info")) {
                        MessageProcessor.processMessage("incorrect-args", MessageType.ERROR, 0, commandSender);
                        return;
                    }
                    if (args[1].equalsIgnoreCase("info")) {
                    if (!commandSender.hasPermission("pvdc.ping-mode-set-others") && !(commandSender instanceof org.bukkit.command.ConsoleCommandSender)) {
                        MessageProcessor.processMessage("no-permission", MessageType.ERROR, 0, commandSender);
                        return;
                    }
                        for (Player online : Bukkit.getOnlinePlayers()) MessageProcessor.processMessage("ping-info", MessageType.SUCCESS, Storage.isPingMode(online), commandSender);
                        return;
                    }
                    boolean mode = args[1].equalsIgnoreCase("on");
                    for (Player online : Bukkit.getOnlinePlayers()) setPingMode(commandSender, mode, online);
                    return;
                }
                Player target = Bukkit.getPlayer(targetName);

                if (!args[1].equalsIgnoreCase("on") && !args[1].equalsIgnoreCase("off") && !args[1].equalsIgnoreCase("info")) {
                    MessageProcessor.processMessage("incorrect-args", MessageType.ERROR, 0, commandSender);
                    return;
                }

                if (args[1].equalsIgnoreCase("info")) {
                    if (!commandSender.hasPermission("pvdc.ping-mode-set-others") && !(commandSender instanceof org.bukkit.command.ConsoleCommandSender)) {
                        MessageProcessor.processMessage("no-permission", MessageType.ERROR, 0, commandSender);
                        return;
                    }
                    if (target != null) {
                        MessageProcessor.processMessage("ping-info", MessageType.SUCCESS, Storage.isPingMode(target), commandSender);
                    } else {
                        MessageProcessor.processMessage("not-offline-cmd", MessageType.ERROR, 0, commandSender);
                    }
                    return;
                }

                boolean mode = args[1].equalsIgnoreCase("on");

                if (target == null) {
                    MessageProcessor.processMessage("not-offline-cmd", MessageType.ERROR, 0, commandSender);
                } else if (commandSender == target) {
                    setSelfPingMode(commandSender, mode);
                } else {
                    setPingMode(commandSender, mode, target);
                }
            }
        }
    }
    public static void setSelfPingMode(CommandSender commandSender, boolean pingMode) {
        if (plugin.getPingOptimiserConfig().getBoolean("enabled")) {
            if (commandSender.hasPermission("pvdc.ping-mode-set-self")) {
                final Player player = (Player) commandSender;
                
                Storage.setPingMode(player, pingMode);
                MessageProcessor.processMessage("ping-mode-change-self", MessageType.SUCCESS, pingMode, commandSender);
                
                ViewDistanceUtility.applyOptimalViewDistance(
                    ViewDistanceContextFactory.createStandardContext(player)
                );

            } else {
                MessageProcessor.processMessage("no-permission", MessageType.ERROR, 0, commandSender);
            }
        } else {
            MessageProcessor.processMessage("ping-mode-disabled", MessageType.ERROR, commandSender);
        }
    }
    public static void setPingMode(CommandSender commandSender, boolean pingMode, Player target) {
        if (plugin.getPingOptimiserConfig().getBoolean("enabled")) {
            if (commandSender.hasPermission("pvdc.ping-mode-set-others")) {
                Storage.setPingMode(target, pingMode);
                
                MessageProcessor.processMessage("ping-mode-change", MessageType.SUCCESS, pingMode, target);
                MessageProcessor.processMessage("ping-mode-change-others", MessageType.SUCCESS, pingMode, commandSender);
                
                ViewDistanceUtility.applyOptimalViewDistance(
                    ViewDistanceContextFactory.createStandardContext(target)
                );

            } else {
                MessageProcessor.processMessage("no-permission", MessageType.ERROR, 0, commandSender);
            }
        } else {
            MessageProcessor.processMessage("ping-mode-disabled", MessageType.ERROR, commandSender);
        }
    }
}
