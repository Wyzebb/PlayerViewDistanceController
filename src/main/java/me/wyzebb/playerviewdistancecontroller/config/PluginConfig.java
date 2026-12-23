package me.wyzebb.playerviewdistancecontroller.config;

import me.wyzebb.playerviewdistancecontroller.Database;
import org.bukkit.configuration.file.FileConfiguration;

import static me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class PluginConfig {

    private final FileConfiguration config;

    /** Creates an instance.
     * @param config parameter used by this operation
     */
    public PluginConfig(FileConfiguration config) {
        this.config = config;
    }

    // View Distance Settings
    /** Returns the getDefaultDistance value.
     * @return the result of this operation
     */
    public int getDefaultDistance() {
        return config.getInt(ConfigKeys.DEFAULT_DISTANCE, 32);
    }

    /** Returns the getBedrockDefaultDistance value.
     * @return the result of this operation
     */
    public int getBedrockDefaultDistance() {
        return config.getInt(ConfigKeys.BEDROCK_DEFAULT_DISTANCE, 32);
    }

    /** Returns the getMaxDistance value.
     * @return the result of this operation
     */
    public int getMaxDistance() {
        return config.getInt(ConfigKeys.MAX_DISTANCE, 32);
    }

    /** Returns the getMinDistance value.
     * @return the result of this operation
     */
    public int getMinDistance() {
        return config.getInt(ConfigKeys.MIN_DISTANCE, 2);
    }

    // AFK Settings
    /** Returns the isAfkChunkLimiterEnabled value.
     * @return the result of this operation
     */
    public boolean isAfkChunkLimiterEnabled() {
        return config.getBoolean(ConfigKeys.AFK_CHUNK_LIMITER, true);
    }

    /** Returns the isAfkOnJoinEnabled value.
     * @return the result of this operation
     */
    public boolean isAfkOnJoinEnabled() {
        return config.getBoolean(ConfigKeys.AFK_ON_JOIN, false);
    }

    /** Returns the getAfkTime value.
     * @return the result of this operation
     */
    public int getAfkTime() {
        return config.getInt(ConfigKeys.AFK_TIME, 120);
    }

    /** Returns the getAfkChunks value.
     * @return the result of this operation
     */
    public int getAfkChunks() {
        return config.getInt(ConfigKeys.AFK_CHUNKS, 2);
    }

    /** Returns the canSpectatorsAfk value.
     * @return the result of this operation
     */
    public boolean canSpectatorsAfk() {
        return config.getBoolean(ConfigKeys.AFK_SPECTATORS, true);
    }

    /** Returns the isVoidAfkEnabled value.
     * @return the result of this operation
     */
    public boolean isVoidAfkEnabled() {
        return config.getBoolean(ConfigKeys.AFK_VOID_WORLD, false);
    }

    // Display Settings
    /** Returns the msgOnJoin value.
     * @return the result of this operation
     */
    public boolean msgOnJoin() {
        return config.getBoolean(ConfigKeys.MSG_ON_JOIN, true);
    }

    /** Returns the msgOnJoinMax value.
     * @return the result of this operation
     */
    public boolean msgOnJoinMax() {
        return config.getBoolean(ConfigKeys.MSG_ON_JOIN_MAX, false);
    }

    /** Returns the msgOnJoinMaxView value.
     * @return the result of this operation
     */
    public boolean msgOnJoinMaxView() {
        return config.getBoolean(ConfigKeys.MSG_ON_JOIN_MAX_VIEW, true);
    }

    /** Returns the msgOnWorldChange value.
     * @return the result of this operation
     */
    public boolean msgOnWorldChange() {
        return config.getBoolean(ConfigKeys.MSG_ON_WORLD_CHANGE, false);
    }

    // Color Settings
    /** Returns the getPrefix value.
     * @return the result of this operation
     */
    public String getPrefix() {
        return config.getString(ConfigKeys.PREFIX, "§l(!)");
    }

    /** Returns the getColor value.
     * @return the result of this operation
     */
    public String getColor() {
        return config.getString(ConfigKeys.INFO_COLOR, "§e");
    }

    /** Returns the getSuccessColor value.
     * @return the result of this operation
     */
    public String getSuccessColor() {
        return config.getString(ConfigKeys.SUCCESS_COLOR, "§a");
    }

    /** Returns the getErrorColor value.
     * @return the result of this operation
     */
    public String getErrorColor() {
        return config.getString(ConfigKeys.ERROR_COLOR, "§c");
    }

    // Feature Settings
    /** Returns the useClientViewDistance value.
     * @return the result of this operation
     */
    public boolean useClientViewDistance() {
        return config.getBoolean(ConfigKeys.USE_CLIENT_VIEW_DISTANCE, false);
    }

    /** Returns the isSyncSimulationDistanceEnabled value.
     * @return the result of this operation
     */
    public boolean isSyncSimulationDistanceEnabled() {
        return config.getBoolean(ConfigKeys.SYNC_SIMULATION_DISTANCE, true);
    }

    /** Returns the isUpdateCheckerEnabled value.
     * @return the result of this operation
     */
    public boolean isUpdateCheckerEnabled() {
        return config.getBoolean(ConfigKeys.UPDATE_CHECKER_ENABLED, true);
    }

    /** Returns the recalculateViewDistanceOnWorldChange value.
     * @return the result of this operation
     */
    public boolean recalculateViewDistanceOnWorldChange() {
        return config.getBoolean(ConfigKeys.RECALCULATE_VD_ON_WORLD_CHANGE, false);
    }

    /** Performs the savePlayerData operation.
     * @return the result of this operation
     */
    public boolean savePlayerData() {
        return config.getBoolean(ConfigKeys.SAVE_PLAYER_DATA, true);
    }

    /** Returns the isListOfflinePlayers value.
     * @return the result of this operation
     */
    public boolean isListOfflinePlayers() {
        return config.getBoolean(ConfigKeys.LIST_OFFLINE_PLAYERS, false);
    }

    /** Returns the getDatabaseType value.
     * @return the result of this operation
     */
    public Database.StorageType getDatabaseType() {
        return Database.StorageType.valueOf(config.getString(ConfigKeys.STORAGE_METHOD, "sqlite").toUpperCase());
    }

    /** Returns the getDatabaseHost value.
     * @return the result of this operation
     */
    public String getDatabaseHost() {
        return config.getString(ConfigKeys.DB_HOST, "");
    }

    /** Returns the getDatabasePort value.
     * @return the result of this operation
     */
    public String getDatabasePort() {
        return config.getString(ConfigKeys.DB_PORT, "");
    }

    /** Returns the getDatabaseDatabase value.
     * @return the result of this operation
     */
    public String getDatabaseDatabase() {
        return config.getString(ConfigKeys.DB_DATABASE, "");
    }

    /** Returns the getDatabaseUsername value.
     * @return the result of this operation
     */
    public String getDatabaseUsername() {
        return config.getString(ConfigKeys.DB_USERNAME, "");
    }

    /** Returns the getDatabasePassword value.
     * @return the result of this operation
     */
    public String getDatabasePassword() {
        return config.getString(ConfigKeys.DB_PASSWORD, "");
    }

    /** Returns the getSqlitePath value.
     * @return the result of this operation
     */
    public String getSqlitePath() {
        final String DEFAULT = plugin.getDataFolder().getAbsolutePath() + "/pvdc-data.db";

        String sqlitePath = config.getString(ConfigKeys.SQLITE_PATH, DEFAULT);
        if (sqlitePath.equals("auto")) {
            return DEFAULT;
        } else {
            return sqlitePath;
        }
    }

    /** Returns the isWorldIndependent value.
     * @return the result of this operation
     */
    public boolean isWorldIndependent() {
        return config.getBoolean(ConfigKeys.WORLD_INDEPENDENT, false);
    }
}
