package me.wyzebb.playerviewdistancecontroller.commands.subcommands;

import me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController;
import org.bukkit.command.CommandSender;

public class ReloadCommand extends SubCommand {
    @Override public String getName() { return "reload"; }
    @Override public String getDescription() { return "Reload PVDC configuration"; }
    @Override public String getSyntax() { return "/pvdc reload"; }
    @Override public void performCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("pvdc.reload")) { sender.sendMessage("§cYou do not have permission."); return; }
        if (args.length != 1) { sender.sendMessage("§cUsage: /pvdc reload"); return; }
        try { PlayerViewDistanceController.plugin.reloadPluginConfiguration(); sender.sendMessage("§aPVDC configuration reloaded."); }
        catch (Exception ex) { sender.sendMessage("§cPVDC reload failed: " + ex.getMessage()); }
    }
}
