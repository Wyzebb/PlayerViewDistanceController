package me.wyzebb.playerviewdistancecontroller.commands.subcommands;

import me.wyzebb.playerviewdistancecontroller.data.Storage;
import me.wyzebb.playerviewdistancecontroller.data.ViewDistanceCalculationContext;
import me.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import me.wyzebb.playerviewdistancecontroller.lang.MessageType;
import me.wyzebb.playerviewdistancecontroller.utility.ClampAmountUtility;
import me.wyzebb.playerviewdistancecontroller.utility.ViewDistanceUtility;
import me.wyzebb.playerviewdistancecontroller.integrations.IntegrationManager;
import me.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import static me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class SetCommand extends SubCommand {

    @Override
    public String getName() {
        return "set";
    }
    @Override
    public String getDescription() {
        return plugin.getMessagesConfig().getString("set-cmd-description");
    }
    @Override
    public String getSyntax() {
        return "/pvdc set <chunks> [player]";
    }
    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        if (args.length < 2 || args.length > 3) {
            MessageProcessor.processMessage("incorrect-args", MessageType.ERROR, 0, commandSender);
        } else {
            int amount;

            try {
                amount = Integer.parseInt(args[1]);
                amount = ClampAmountUtility.clampChunkValue(amount);
            } catch (Exception e) {
                MessageProcessor.processMessage("incorrect-args", MessageType.ERROR, 0, commandSender);
                return;
            }

            if (args.length == 2) {
                if (commandSender instanceof Player) {
                    setSelf(commandSender, amount);
                } else {
                    MessageProcessor.processMessage("not-player", MessageType.ERROR, 0, commandSender);
                }

            } else {
                if (!ClampAmountUtility.isNumeric(args[1])) {
                    MessageProcessor.processMessage("incorrect-args", MessageType.ERROR, 0, commandSender);
                    return;
                }

                if (args[2].equals("*")) {
                    if (!commandSender.hasPermission("pvdc.set-others") && !(commandSender instanceof ConsoleCommandSender)) {
                        MessageProcessor.processMessage("no-permission", MessageType.ERROR, 0, commandSender);
                        return;
                    }
                    for (Player target : Bukkit.getOnlinePlayers()) {
                        setOthers(commandSender, target, amount);
                    }
                    return;
                }

                OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);

                if (commandSender instanceof Player senderPlayer && senderPlayer.getUniqueId().equals(target.getUniqueId())) {
                    setSelf(commandSender, amount);
                } else {
                    setOthers(commandSender, target, amount);
                }
            }
        }
    }
    public static void setSelf(CommandSender commandSender, int amount) {
        if (!(commandSender instanceof Player player)) {
            MessageProcessor.processMessage("not-player", MessageType.ERROR, 0, commandSender);
            return;
        }
        if (commandSender.hasPermission("pvdc.set-self")) {
            int luckpermsMax = IntegrationManager.getLuckpermsDistance(player);

            if (luckpermsMax >= amount || commandSender.hasPermission("pvdc.bypass-maxdistance")) {
                ViewDistanceCalculationContext context = ViewDistanceContextFactory.createSelfCommandContext(player, amount);
                ViewDistanceUtility.applyOptimalViewDistance(context);
            } else {
                MessageProcessor.processMessage("chunks-too-high", MessageType.ERROR, luckpermsMax, commandSender);
            }

        } else {
            MessageProcessor.processMessage("no-permission", MessageType.ERROR, 0, commandSender);
        }
    }
    public static void setOthers(CommandSender commandSender, OfflinePlayer target, int amount) {
        if (commandSender.hasPermission("pvdc.set-others") || commandSender instanceof ConsoleCommandSender) {
            if (!target.isOnline()) {
                // We cannot determine the world for an offline player
                if (plugin.getPluginConfig().isWorldIndependent()) {
                    MessageProcessor.processMessage("not-offline-cmd", MessageType.ERROR, 0, commandSender);
                    return;
                }
            }

            if (target.isOnline()) {
                final Player player = (Player) target;

                final ViewDistanceCalculationContext ctx = ViewDistanceContextFactory.createCommandContext(player, amount);
                final ViewDistanceUtility.ViewDistanceResult result = ViewDistanceUtility.applyOptimalViewDistance(ctx);
                final int appliedAmount = result.viewDistance();

                MessageProcessor.processMessage("target-view-distance-change", MessageType.SUCCESS, target, appliedAmount, player);
            } else {
                // Use "DEFAULT" as we cannot determine the world of an offline player
                Storage.setAdminChunks(target, "DEFAULT", amount);
                MessageProcessor.processMessage("sender-view-distance-change", MessageType.SUCCESS, target, amount, commandSender);
            }
        } else {
            MessageProcessor.processMessage("no-permission", MessageType.ERROR, 0, commandSender);
        }
    }
}
