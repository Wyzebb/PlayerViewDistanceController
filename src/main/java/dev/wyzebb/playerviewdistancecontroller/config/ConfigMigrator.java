package dev.wyzebb.playerviewdistancecontroller.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Carries settings and messages over from PVDC 2.x. This has to run before the config updater, which removes keys
 * that aren't in the bundled files.
 */
public final class ConfigMigrator {
    private static final Map<String, String> RENAMED_KEYS = Map.ofEntries(
            Map.entry("display-msg-on-join", ConfigKeys.MSG_ON_JOIN),
            Map.entry("display-max-join-msg", ConfigKeys.MSG_ON_JOIN_MAX),
            Map.entry("display-max-change-join-msg", ConfigKeys.MSG_ON_JOIN_MAX_VIEW),
            Map.entry("afkOnJoin", ConfigKeys.AFK_ON_JOIN),
            Map.entry("afkTime", ConfigKeys.AFK_TIME),
            Map.entry("afkChunks", ConfigKeys.AFK_CHUNKS),
            Map.entry("spectators-can-afk", ConfigKeys.AFK_SPECTATORS),
            Map.entry("zero-chunks-afk", ConfigKeys.AFK_VOID_WORLD),
            Map.entry("recalculate-vd-on-world-change", ConfigKeys.RECALCULATE_VD_ON_WORLD_CHANGE),
            Map.entry("send-msg-on-world-change", ConfigKeys.MSG_ON_WORLD_CHANGE),
            Map.entry("send-dynamic-msgs", ConfigKeys.MSG_ON_DYNAMIC_MODE)
    );

    // 2.x used one string for the prefix and the message colour, such as "§e§l(!) §e"
    private static final Pattern OLD_PREFIX = Pattern.compile("^(.*?)\\s*((?:§[0-9a-fk-orxA-FK-ORX])*)\\s*$");

    private final File dataFolder;
    private final Logger logger;

    public ConfigMigrator(File dataFolder, Logger logger) {
        this.dataFolder = dataFolder;
        this.logger = logger;
    }

    /** Migrates 2.x messages and settings if there are any. */
    public void migrate() throws IOException {
        final File configFile = new File(dataFolder, "config.yml");
        if (!configFile.isFile()) return;

        final YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        migrateMessages(config.getString("language", "en_US"));

        final boolean isOld = config.contains("colour") || RENAMED_KEYS.keySet().stream().anyMatch(config::contains);
        if (!isOld) return;

        final File backup = new File(dataFolder, "config-2.x-backup.yml");
        Files.copy(configFile.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);

        RENAMED_KEYS.forEach((oldKey, newKey) -> {
            if (config.contains(oldKey)) config.set(newKey, config.get(oldKey));
        });

        migrateColour(config, "colour", ConfigKeys.INFO_COLOR, true);
        migrateColour(config, "success-colour", ConfigKeys.SUCCESS_COLOR, false);
        migrateColour(config, "error-colour", ConfigKeys.ERROR_COLOR, false);

        config.save(configFile);
        logger.info("Migrated config.yml from 2.x. The old file was saved as " + backup.getName());
    }

    private void migrateColour(YamlConfiguration config, String oldKey, String colourKey, boolean setPrefix) {
        final String old = config.getString(oldKey);
        if (old == null) return;

        final Matcher matcher = OLD_PREFIX.matcher(old);
        if (!matcher.matches()) return;

        final String colour = matcher.group(2);
        config.set(colourKey, colour);

        if (setPrefix) {
            final String prefix = matcher.group(1);
            config.set(ConfigKeys.PREFIX, prefix.startsWith(colour) ? prefix.substring(colour.length()) : prefix);
        }
    }

    private void migrateMessages(String language) throws IOException {
        final File messagesFile = new File(dataFolder, "messages.yml");
        final File oldFile = new File(dataFolder, "lang/" + language + ".yml");
        if (messagesFile.exists() || !oldFile.isFile()) return;

        final YamlConfiguration old = YamlConfiguration.loadConfiguration(oldFile);
        final YamlConfiguration messages = new YamlConfiguration();
        copySection(old.getConfigurationSection("messages"), messages, "");
        copySection(old.getConfigurationSection("commands"), messages, "-cmd-description");

        messages.save(messagesFile);
        logger.info("Migrated lang/" + language + ".yml to messages.yml");
    }

    private static void copySection(ConfigurationSection from, YamlConfiguration to, String suffix) {
        if (from == null) return;
        for (final String key : from.getKeys(false)) {
            to.set(key + suffix, from.getString(key));
        }
    }
}
