package dev.wyzebb.playerviewdistancecontroller.commands.subcommands;

import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import dev.wyzebb.playerviewdistancecontroller.integrations.IntegrationManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/**
 * Shows everything that affects a player's view distance.
 */
public class InfoCommand extends SubCommand {

    @Override
    public String getName() {
        return "info";
    }

    @Override
    public String getSyntax() {
        return "/pvdc info [player]";
    }

    @Override
    public boolean isVisibleTo(CommandSender commandSender) {
        return hasAnyPermission(commandSender, "pvdc.info-self", "pvdc.info-others");
    }

    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        if (args.length > 2 || (args.length == 1 && !(commandSender instanceof Player))) {
            sendError(commandSender, "incorrect-args");
            return;
        }

        if (args.length == 2 && args[1].equals(EVERYONE)) {
            if (!checkPermission(commandSender, "pvdc.info-others")) return;
            for (final Player online : Bukkit.getOnlinePlayers()) sendInfo(online, commandSender);
        } else if (commandSender instanceof Player player && (args.length == 1 || args[1].equalsIgnoreCase(player.getName()))) {
            if (checkPermission(player, "pvdc.info-self")) sendInfo(player, player);
        } else {
            if (!checkPermission(commandSender, "pvdc.info-others")) return;
            final OfflinePlayer target = findPlayer(commandSender, args[1]);
            if (target != null) sendInfo(target, commandSender);
        }
    }

    private static void sendInfo(OfflinePlayer target, CommandSender commandSender) {
        final Player online = target.getPlayer();

        commandSender.sendMessage("§6=== PVDC View Distance Info for " + getName(target) + " ===");

        if (online != null) {
            commandSender.sendMessage("§aApplied View Distance: §f" + online.getViewDistance() + " chunks");
        } else {
            commandSender.sendMessage("§cPlayer is OFFLINE - showing saved data only");
        }

        if (online == null && plugin.getPluginConfig().isWorldIndependent()) {
            commandSender.sendMessage("§cWorld-specific data not available for offline players");
        } else {
            final String world = Storage.getWorldKey(target);
            final int preference = Storage.getChunks(target, world);
            final int adminOverride = Storage.getAdminChunks(target, world);

            commandSender.sendMessage("§aPlayer Preference: §f" + (preference > 0 ? preference + " chunks" : "not set"));
            if (adminOverride > 0) commandSender.sendMessage("§eAdmin Override: §f" + adminOverride + " chunks");
        }

        if (online != null) commandSender.sendMessage("§aClient Setting: §f" + online.getClientViewDistance() + " chunks");
        commandSender.sendMessage("§aPermission Max: §f" + ViewDistanceContextFactory.getPermissionMaxDistance(target) + " chunks");

        if (online != null) commandSender.sendMessage("§aPlayer State: §f" + plugin.getStateManager().getPlayerState(target.getUniqueId()));
        commandSender.sendMessage("§aPlayer Type: §f" + (IntegrationManager.isBedrockPlayer(target.getUniqueId()) ? "Bedrock" : "Java"));

        commandSender.sendMessage("§aPing Mode: " + (!plugin.isPingModeAvailable() ? "§cDISABLED" : Storage.isPingMode(target) ? "§aON" : "§cOFF"));
        commandSender.sendMessage("§aDynamic Mode: " + (plugin.isDynamicModeEnabled() ? "§aON§f (-" + plugin.getKnownDynamicReduction(target.getUniqueId()) + " chunks)" : "§cOFF"));
        commandSender.sendMessage("§aClient Optimization: " + (plugin.getPluginConfig().useClientViewDistance() ? "§aENABLED" : "§cDISABLED"));
        commandSender.sendMessage("§6========================");
    }
}
