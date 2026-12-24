package dev.wyzebb.playerviewdistancecontroller.lang;

import dev.wyzebb.playerviewdistancecontroller.config.PluginConfig;
import org.bukkit.command.CommandSender;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Sends messages from messages.yml. */
public final class MessageProcessor {

    private MessageProcessor() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Sends a message with the configured prefix and colour, unless it is set to "none".
     *
     * @param key message key in messages.yml
     * @param placeholders placeholder names without braces, each followed by its value
     */
    public static void processMessage(String key, MessageType type, CommandSender sendTo, Object... placeholders) {
        final String message = getText(key, placeholders);
        if (message.isEmpty() || message.equalsIgnoreCase("none")) return;

        final PluginConfig config = plugin.getPluginConfig();
        final String colour = switch (type) {
            case SUCCESS -> config.getSuccessColor();
            case ERROR -> config.getErrorColor();
            case INFO -> config.getColor();
        };
        final String prefix = config.getPrefix();
        sendTo.sendMessage(prefix.isEmpty() ? colour + message : colour + prefix + " §r" + colour + message);
    }

    /** Gets a message without the prefix, for use in menus and descriptions. */
    public static String getText(String key, Object... placeholders) {
        String text = plugin.getMessagesConfig().getString(key, "Message key '" + key + "' not found!");
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace("{" + placeholders[i] + "}", String.valueOf(placeholders[i + 1]));
        }
        return text;
    }

    /** Gets the word used for a mode being on or off. */
    public static String getModeText(boolean enabled) {
        return getText(enabled ? "mode-on" : "mode-off");
    }
}
