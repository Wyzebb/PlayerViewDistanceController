package dev.wyzebb.playerviewdistancecontroller.config;

import dev.wyzebb.playerviewdistancecontroller.Database;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.util.Locale;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Typed access to config.yml. Defaults here match the bundled file. */
public class PluginConfig {
    private static final String DEFAULT_SQLITE_FILE = "pvdc-data.db";

    private final FileConfiguration config;

    public PluginConfig(FileConfiguration config) {
        this.config = config;
    }

    // View Distance Settings
    public int getDefaultDistance() {
        return config.getInt(ConfigKeys.DEFAULT_DISTANCE, 32);
    }

    public int getBedrockDefaultDistance() {
        return config.getInt(ConfigKeys.BEDROCK_DEFAULT_DISTANCE, 32);
    }

    public int getMaxDistance() {
        return config.getInt(ConfigKeys.MAX_DISTANCE, 32);
    }

    public int getMinDistance() {
        return config.getInt(ConfigKeys.MIN_DISTANCE, 2);
    }

    // AFK Settings
    public boolean isAfkChunkLimiterEnabled() {
        return config.getBoolean(ConfigKeys.AFK_CHUNK_LIMITER, true);
    }

    public boolean isAfkOnJoinEnabled() {
        return config.getBoolean(ConfigKeys.AFK_ON_JOIN, false);
    }

    /** @return seconds without activity before a player is AFK */
    public int getAfkTime() {
        return config.getInt(ConfigKeys.AFK_TIME, 60);
    }

    public int getAfkChunks() {
        return config.getInt(ConfigKeys.AFK_CHUNKS, 2);
    }

    /** @return whether spectators are exempt from AFK limiting */
    public boolean doSpectatorsBypassAfk() {
        return config.getBoolean(ConfigKeys.AFK_SPECTATORS, true);
    }

    public boolean isVoidAfkEnabled() {
        return config.getBoolean(ConfigKeys.AFK_VOID_WORLD, false);
    }

    // Message Settings
    public boolean msgOnJoin() {
        return config.getBoolean(ConfigKeys.MSG_ON_JOIN, true);
    }

    public boolean msgOnJoinMax() {
        return config.getBoolean(ConfigKeys.MSG_ON_JOIN_MAX, false);
    }

    public boolean msgOnJoinMaxView() {
        return config.getBoolean(ConfigKeys.MSG_ON_JOIN_MAX_VIEW, true);
    }

    public boolean msgOnWorldChange() {
        return config.getBoolean(ConfigKeys.MSG_ON_WORLD_CHANGE, false);
    }

    public boolean msgOnDynamicMode() {
        return config.getBoolean(ConfigKeys.MSG_ON_DYNAMIC_MODE, false);
    }

    // Colour Settings
    public String getPrefix() {
        return config.getString(ConfigKeys.PREFIX, "§l(!)");
    }

    public String getColor() {
        return config.getString(ConfigKeys.INFO_COLOR, "§e");
    }

    public String getSuccessColor() {
        return config.getString(ConfigKeys.SUCCESS_COLOR, "§a");
    }

    public String getErrorColor() {
        return config.getString(ConfigKeys.ERROR_COLOR, "§c");
    }

    // Feature Settings
    public boolean useClientViewDistance() {
        return config.getBoolean(ConfigKeys.USE_CLIENT_VIEW_DISTANCE, false);
    }

    public boolean isSyncSimulationDistanceEnabled() {
        return config.getBoolean(ConfigKeys.SYNC_SIMULATION_DISTANCE, true);
    }

    public boolean isUpdateCheckerEnabled() {
        return config.getBoolean(ConfigKeys.UPDATE_CHECKER_ENABLED, true);
    }

    /** @return whether to recalculate on world change, which separate per-world settings always need */
    public boolean recalculateViewDistanceOnWorldChange() {
        return isWorldIndependent() || config.getBoolean(ConfigKeys.RECALCULATE_VD_ON_WORLD_CHANGE, false);
    }

    public boolean isListOfflinePlayers() {
        return config.getBoolean(ConfigKeys.LIST_OFFLINE_PLAYERS, false);
    }

    // Storage Settings
    public boolean savePlayerData() {
        return config.getBoolean(ConfigKeys.SAVE_PLAYER_DATA, true);
    }

    public boolean isWorldIndependent() {
        return config.getBoolean(ConfigKeys.WORLD_INDEPENDENT, false);
    }

    /** @return the configured storage type, or SQLite if the setting isn't valid */
    public Database.StorageType getDatabaseType() {
        final String method = config.getString(ConfigKeys.STORAGE_METHOD, "sqlite");
        try {
            return Database.StorageType.valueOf(method.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Unknown storage-method '" + method + "' in config.yml! Using sqlite instead");
            return Database.StorageType.SQLITE;
        }
    }

    /** @return the SQLite file, where relative paths start in the plugin's folder */
    public File getSqliteFile() {
        final String path = config.getString(ConfigKeys.SQLITE_FILE, "auto");
        final File file = new File(path.isBlank() || path.equalsIgnoreCase("auto") ? DEFAULT_SQLITE_FILE : path);
        return file.isAbsolute() ? file : new File(plugin.getDataFolder(), file.getPath());
    }

    public String getDatabaseHost() {
        return config.getString(ConfigKeys.DB_HOST, "localhost");
    }

    public String getDatabasePort() {
        return config.getString(ConfigKeys.DB_PORT, "3306");
    }

    public String getDatabaseName() {
        return config.getString(ConfigKeys.DB_DATABASE, "pvdc");
    }

    public String getDatabaseUsername() {
        return config.getString(ConfigKeys.DB_USERNAME, "");
    }

    public String getDatabasePassword() {
        return config.getString(ConfigKeys.DB_PASSWORD, "");
    }
}
