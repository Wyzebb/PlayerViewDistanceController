package dev.wyzebb.playerviewdistancecontroller.commands;

import dev.wyzebb.playerviewdistancecontroller.commands.subcommands.*;
import dev.wyzebb.playerviewdistancecontroller.commands.subcommands.*;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import dev.wyzebb.playerviewdistancecontroller.utility.ClampAmountUtility;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class CommandManager implements TabExecutor {
    private static final String CHUNKS_HINT = "<chunks>";

    private final HelpCommand helpCommand = new HelpCommand(this);
    private final List<SubCommand> subcommands = List.of(
            new SetCommand(),
            new GetCommand(),
            new ResetCommand(),
            new InfoCommand(),
            helpCommand,
            new PingModeCommand(),
            new DynamicModeCommand(),
            new DatabaseCommand(),
            new MenuCommand(),
            new ReloadCommand()
    );

    public List<SubCommand> getSubcommands() {
        return subcommands;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command cmd, @NotNull String s, @NotNull String[] args) {
        if (args.length == 0) {
            helpCommand.performCommand(commandSender, args);
            return true;
        }

        for (final SubCommand subcommand : subcommands) {
            if (args[0].equalsIgnoreCase(subcommand.getName())) {
                subcommand.performCommand(commandSender, args);
                return true;
            }
        }

        try {
            // Shorthand for /pvdc set <chunks>
            if (args.length == 1) {
                SetCommand.setSelf(commandSender, ClampAmountUtility.clampChunkValue(Integer.parseInt(args[0])));
                return true;
            }
        } catch (NumberFormatException ignored) {
            // Not a number, so it isn't a valid command
        }
        MessageProcessor.processMessage("incorrect-args", MessageType.ERROR, commandSender);
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender commandSender, @NotNull Command cmd, @NotNull String s, @NotNull String[] args) {
        final List<String> suggestions = new ArrayList<>();

        if (args.length == 1) {
            for (final SubCommand subcommand : subcommands) {
                if (subcommand.isVisibleTo(commandSender)) suggestions.add(subcommand.getName());
            }
            if (commandSender.hasPermission("pvdc.set-self")) addChunksHint(suggestions, args[0]);
        } else {
            final boolean isVisible = subcommands.stream()
                    .anyMatch(subcommand -> subcommand.getName().equalsIgnoreCase(args[0]) && subcommand.isVisibleTo(commandSender));
            if (!isVisible) return suggestions;

            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "get", "reset", "info", "db" -> {
                    if (args.length == 2) addPlayers(suggestions);
                }
                case "set" -> {
                    if (args.length == 2) addChunksHint(suggestions, args[1]);
                    if (args.length == 3) addPlayers(suggestions);
                }
                case "ping" -> {
                    if (args.length == 2) suggestions.addAll(List.of("on", "off", "info"));
                    if (args.length == 3) addPlayers(suggestions);
                }
                case "dynamic" -> {
                    if (args.length == 2) suggestions.addAll(List.of("on", "off", "info"));
                }
                default -> {
                    // No more arguments
                }
            }
        }

        final String input = args[args.length - 1].toLowerCase(Locale.ROOT);
        suggestions.removeIf(suggestion -> !suggestion.equals(CHUNKS_HINT) && !suggestion.toLowerCase(Locale.ROOT).startsWith(input));
        return suggestions;
    }

    private static void addChunksHint(List<String> suggestions, String input) {
        if (input.isEmpty() || input.chars().allMatch(Character::isDigit)) suggestions.add(CHUNKS_HINT);
    }

    private static void addPlayers(List<String> suggestions) {
        suggestions.add(SubCommand.EVERYONE);

        if (plugin.getPluginConfig().isListOfflinePlayers()) {
            for (final OfflinePlayer player : Bukkit.getOfflinePlayers()) {
                if (player.getName() != null) suggestions.add(player.getName());
            }
        } else {
            for (final Player player : Bukkit.getOnlinePlayers()) suggestions.add(player.getName());
        }
    }
}
