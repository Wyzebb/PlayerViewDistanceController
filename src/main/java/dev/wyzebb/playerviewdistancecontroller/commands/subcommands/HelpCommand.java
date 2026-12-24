package dev.wyzebb.playerviewdistancecontroller.commands.subcommands;

import dev.wyzebb.playerviewdistancecontroller.commands.CommandManager;
import org.bukkit.command.CommandSender;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class HelpCommand extends SubCommand {
    private final CommandManager commandManager;

    public HelpCommand(CommandManager commandManager) {
        this.commandManager = commandManager;
    }

    @Override
    public String getName() {
        return "help";
    }

    @Override
    public String getSyntax() {
        return "/pvdc help";
    }

    @Override
    public boolean isVisibleTo(CommandSender commandSender) {
        return true;
    }

    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        commandSender.sendMessage("§c§l---------- PVDC §e§lv" + plugin.getDescription().getVersion() + " §c§lCommand Help ----------");

        for (final SubCommand subcommand : commandManager.getSubcommands()) {
            if (!subcommand.isVisibleTo(commandSender)) continue;
            commandSender.sendMessage("§c§l" + subcommand.getSyntax() + " - §e" + subcommand.getDescription());
        }
    }
}
