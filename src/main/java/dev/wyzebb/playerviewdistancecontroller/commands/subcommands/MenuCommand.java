package dev.wyzebb.playerviewdistancecontroller.commands.subcommands;

import dev.wyzebb.playerviewdistancecontroller.menu.PlayerSelectionMenu;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MenuCommand extends SubCommand {
    private static final String PERMISSION = "pvdc.set-others";

    @Override
    public String getName() {
        return "menu";
    }

    @Override
    public String getSyntax() {
        return "/pvdc menu";
    }

    @Override
    public boolean isVisibleTo(CommandSender commandSender) {
        return hasPermission(commandSender, PERMISSION);
    }

    @Override
    public void performCommand(CommandSender commandSender, String[] args) {
        if (args.length != 1) {
            sendError(commandSender, "incorrect-args");
        } else if (!(commandSender instanceof Player player)) {
            sendError(commandSender, "not-player");
        } else if (checkPermission(player, PERMISSION)) {
            new PlayerSelectionMenu(player).open();
        }
    }
}
