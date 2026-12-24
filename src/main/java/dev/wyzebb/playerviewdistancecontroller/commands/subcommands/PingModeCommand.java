package dev.wyzebb.playerviewdistancecontroller.commands.subcommands;

import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import dev.wyzebb.playerviewdistancecontroller.utility.PlayerDataManager;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class PingModeCommand extends SubCommand {
    private static final String SELF_PERMISSION = "pvdc.ping-mode-set-self";
    private static final String OTHERS_PERMISSION = "pvdc.ping-mode-set-others";

    @Override
    public String getName() {
        return "ping";
    }

    @Override
    public String getSyntax() {
        return "/pvdc ping [on/off/info] [player]";
    }

    @Override
    public boolean isVisibleTo(CommandSender commandSender) {
        return hasAnyPermission(commandSender, SELF_PERMISSION, OTHERS_PERMISSION);
    }

    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        final String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "toggle";
        final boolean isValid = args.length == 1 || List.of("on", "off", "info").contains(action);

        if (args.length > 3 || !isValid) {
            sendError(commandSender, "incorrect-args");
        } else if (args.length < 3) {
            if (commandSender instanceof Player player) {
                handleSelf(player, action);
            } else {
                sendError(commandSender, "not-player");
            }
        } else if (commandSender instanceof Player player && args[2].equalsIgnoreCase(player.getName())) {
            handleSelf(player, action);
        } else {
            handleOthers(commandSender, action, args[2]);
        }
    }

    private static void handleSelf(Player player, String action) {
        if (action.equals("info")) {
            MessageProcessor.processMessage("ping-info", MessageType.INFO, player,
                    "mode", MessageProcessor.getModeText(Storage.isPingMode(player)));
            return;
        }
        if (!checkPermission(player, SELF_PERMISSION) || !checkAvailable(player)) return;

        final boolean pingMode = action.equals("toggle") ? !Storage.isPingMode(player) : action.equals("on");
        MessageProcessor.processMessage("ping-mode-change-self", MessageType.SUCCESS, player,
                "mode", MessageProcessor.getModeText(pingMode));
        PlayerDataManager.setPingMode(player, pingMode);
    }

    private static void handleOthers(CommandSender commandSender, String action, String targetName) {
        if (!checkPermission(commandSender, OTHERS_PERMISSION)) return;
        if (!action.equals("info") && !checkAvailable(commandSender)) return;

        final Collection<? extends Player> targets;
        if (targetName.equals(EVERYONE)) {
            targets = Bukkit.getOnlinePlayers();
        } else {
            final Player target = Bukkit.getPlayerExact(targetName);
            if (target == null) {
                sendError(commandSender, "not-offline-cmd");
                return;
            }
            targets = List.of(target);
        }

        for (final Player target : targets) {
            if (action.equals("info")) {
                MessageProcessor.processMessage("ping-info-others", MessageType.INFO, commandSender,
                        "mode", MessageProcessor.getModeText(Storage.isPingMode(target)), "target-player", target.getName());
                continue;
            }

            final boolean pingMode = action.equals("on");
            final String mode = MessageProcessor.getModeText(pingMode);
            MessageProcessor.processMessage("ping-mode-change", MessageType.SUCCESS, target, "mode", mode);
            if (!isSelf(commandSender, target)) {
                MessageProcessor.processMessage("ping-mode-change-others", MessageType.SUCCESS, commandSender,
                        "mode", mode, "target-player", target.getName());
            }
            PlayerDataManager.setPingMode(target, pingMode);
        }
    }

    private static boolean checkAvailable(CommandSender commandSender) {
        if (plugin.isPingModeAvailable()) return true;
        sendError(commandSender, plugin.getPingModeConfig().isEnabled() ? "no-keys-ping" : "ping-mode-disabled");
        return false;
    }
}
