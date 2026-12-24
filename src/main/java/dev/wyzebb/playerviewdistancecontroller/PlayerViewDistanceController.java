package dev.wyzebb.playerviewdistancecontroller;

import com.tchristofferson.configupdater.ConfigUpdater;
import com.tcoded.folialib.FoliaLib;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import dev.wyzebb.playerviewdistancecontroller.commands.CommandManager;
import dev.wyzebb.playerviewdistancecontroller.config.ConfigMigrator;
import dev.wyzebb.playerviewdistancecontroller.config.PerformanceModeConfig;
import dev.wyzebb.playerviewdistancecontroller.config.PluginConfig;
import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.events.PVDCReloadEvent;
import dev.wyzebb.playerviewdistancecontroller.integrations.IntegrationManager;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import dev.wyzebb.playerviewdistancecontroller.listeners.AFKListeners;
import dev.wyzebb.playerviewdistancecontroller.listeners.FoliaWorldListener;
import dev.wyzebb.playerviewdistancecontroller.listeners.MenuListener;
import dev.wyzebb.playerviewdistancecontroller.listeners.UpdateVDListeners;
import dev.wyzebb.playerviewdistancecontroller.state.PlayerStateManager;
import dev.wyzebb.playerviewdistancecontroller.utility.DynamicModeHandler;
import dev.wyzebb.playerviewdistancecontroller.utility.PingModeHandler;
import dev.wyzebb.playerviewdistancecontroller.utility.UpdateChecker;
import dev.wyzebb.playerviewdistancecontroller.utility.ViewDistanceUtility;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class PlayerViewDistanceController extends JavaPlugin {
    private static final int BSTATS_ID = 24498;
    private static final long AFK_CHECK_TICKS = 20;

    public static PlayerViewDistanceController plugin;

    private final FoliaLib foliaLib = new FoliaLib(this);
    private final PlayerStateManager stateManager = new PlayerStateManager();

    // These are read from region threads on Folia
    private volatile PluginConfig pluginConfig;
    private volatile FileConfiguration messagesConfig;
    private volatile PerformanceModeConfig dynamicModeConfig;
    private volatile PerformanceModeConfig pingModeConfig;
    private volatile boolean dynamicModeEnabled;
    private volatile int dynamicReduction;
    // Folia regions tick separately, so each player has the reduction for the region they are in
    private final Map<UUID, Integer> regionReductions = new ConcurrentHashMap<>();

    private WrappedTask dynamicTask;
    private WrappedTask pingTask;

    @Override
    public void onEnable() {
        plugin = this;

        updateConfigFiles();
        loadConfigFiles();

        try {
            Database.getInstance().load();
        } catch (SQLException e) {
            getLogger().log(Level.SEVERE, "Could not connect to the database, so PVDC will be disabled. Check the storage settings in config.yml!", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        new Metrics(this, BSTATS_ID);
        IntegrationManager.enable();

        getServer().getPluginManager().registerEvents(new UpdateVDListeners(), this);
        getServer().getPluginManager().registerEvents(new AFKListeners(), this);
        if (isFolia()) getServer().getPluginManager().registerEvents(new FoliaWorldListener(), this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);

        final CommandManager commandManager = new CommandManager();
        final PluginCommand command = Objects.requireNonNull(getCommand("pvdc"));
        command.setExecutor(commandManager);
        command.setTabCompleter(commandManager);

        if (getPluginConfig().isUpdateCheckerEnabled()) {
            final Thread updateCheck = new Thread(new UpdateChecker(), "PVDC Update Checker");
            updateCheck.setDaemon(true);
            updateCheck.start();
        }

        // Players are already online if the plugin was loaded by /reload
        for (final Player player : Bukkit.getOnlinePlayers()) {
            Storage.onJoin(player);
            stateManager.onPlayerJoin(player);
        }

        foliaLib.getScheduler().runTimer(this::checkAfk, AFK_CHECK_TICKS, AFK_CHECK_TICKS);
        startModes();
        recalculateEveryone();
    }

    @Override
    public void onDisable() {
        Database.getInstance().close();
    }

    // Config

    private void updateConfigFiles() {
        final File folder = getDataFolder();
        try {
            // Settings from 2.x have to be moved before the updater removes keys that no longer exist
            new ConfigMigrator(folder, getLogger()).migrate();

            updateConfigFile("config.yml", List.of());
            updateConfigFile("messages.yml", List.of());
            updateConfigFile("dynamic-mode.yml", List.of("mspt"));
            updateConfigFile("ping-mode.yml", List.of("pings"));
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "Failed to update configuration files", e);
        }
    }

    private void updateConfigFile(String name, List<String> ignoredSections) throws IOException {
        final File file = new File(getDataFolder(), name);
        if (!file.exists()) saveResource(name, false);
        ConfigUpdater.update(this, name, file, ignoredSections);
    }

    private void loadConfigFiles() {
        reloadConfig();
        pluginConfig = new PluginConfig(getConfig());
        messagesConfig = loadYaml("messages.yml");
        dynamicModeConfig = new PerformanceModeConfig(loadYaml("dynamic-mode.yml"), "mspt", getLogger());
        pingModeConfig = new PerformanceModeConfig(loadYaml("ping-mode.yml"), "pings", getLogger());
    }

    private YamlConfiguration loadYaml(String name) {
        return YamlConfiguration.loadConfiguration(new File(getDataFolder(), name));
    }

    /** Reloads the configuration files and applies them to everyone. Storage settings need a restart. */
    public void reloadPluginConfiguration() {
        loadConfigFiles();
        startModes();

        if (!getPluginConfig().isAfkChunkLimiterEnabled()) {
            Bukkit.getOnlinePlayers().forEach(stateManager::markActive);
        }
        recalculateEveryone();
        getServer().getPluginManager().callEvent(new PVDCReloadEvent());
    }

    // Performance modes

    /** Starts or stops both modes to match their configuration. */
    private void startModes() {
        if (pingTask != null) pingTask.cancel();
        pingTask = null;

        if (pingModeConfig.isEnabled()) {
            if (pingModeConfig.hasThresholds()) {
                pingTask = foliaLib.getScheduler().runTimer(PingModeHandler::optimisePingPerPlayer,
                        pingModeConfig.getInterval(), pingModeConfig.getInterval());
            } else {
                getLogger().severe("There are no ping keys in ping-mode.yml! Ping mode will not work until you fix this!");
            }
        }

        if (dynamicModeConfig.isEnabled() && !dynamicModeConfig.hasThresholds()) {
            getLogger().severe("There are no MSPT keys in dynamic-mode.yml! Dynamic mode will not work until you fix this!");
        }
        startDynamicMode(dynamicModeConfig.isEnabled() && dynamicModeConfig.hasThresholds());
    }

    private void startDynamicMode(boolean enabled) {
        if (dynamicTask != null) dynamicTask.cancel();
        dynamicTask = null;

        dynamicReduction = enabled && !isFolia() ? DynamicModeHandler.calculateReduction() : 0;
        regionReductions.clear();
        dynamicModeEnabled = enabled;

        if (enabled) {
            dynamicTask = foliaLib.getScheduler().runTimer(() -> {
                if (isFolia()) {
                    updateRegionReductions();
                    return;
                }
                final int reduction = DynamicModeHandler.calculateReduction();
                if (reduction == dynamicReduction) return;
                dynamicReduction = reduction;
                DynamicModeHandler.applyToEveryone();
            }, dynamicModeConfig.getInterval(), dynamicModeConfig.getInterval());
        }
    }

    private void updateRegionReductions() {
        for (final Player player : Bukkit.getOnlinePlayers()) {
            runForPlayer(player, () -> {
                final int reduction = DynamicModeHandler.calculateReduction();
                final Integer previous = regionReductions.put(player.getUniqueId(), reduction);
                if (previous == null || previous != reduction) DynamicModeHandler.apply(player);
            });
        }
    }

    /** Turns dynamic mode on or off for the server and remembers the choice. */
    public void setDynamicMode(boolean enabled) {
        startDynamicMode(enabled);
        DynamicModeHandler.applyToEveryone();

        final YamlConfiguration config = loadYaml("dynamic-mode.yml");
        config.set("enabled", enabled);
        try {
            config.save(new File(getDataFolder(), "dynamic-mode.yml"));
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "Could not save dynamic-mode.yml", e);
        }
    }

    public boolean isDynamicModeEnabled() {
        return dynamicModeEnabled;
    }

    /**
     * Gets how many chunks dynamic mode is currently removing from a player. On Folia this is worked out if it isn't
     * known yet, so it must run on the thread that owns the player.
     */
    public int getDynamicReduction(Player player) {
        if (!dynamicModeEnabled) return 0;
        if (!isFolia()) return dynamicReduction;
        return regionReductions.computeIfAbsent(player.getUniqueId(), playerId -> DynamicModeHandler.calculateReduction());
    }

    /** Gets the last known number of chunks removed by dynamic mode, from any thread and for players who are offline. */
    public int getKnownDynamicReduction(UUID playerId) {
        return isFolia() ? regionReductions.getOrDefault(playerId, 0) : dynamicReduction;
    }

    /** Forgets anything only needed while a player is online. */
    public void onPlayerQuit(Player player) {
        stateManager.onPlayerQuit(player);
        regionReductions.remove(player.getUniqueId());
    }

    public boolean isFolia() {
        return foliaLib.isFolia();
    }

    /** @return whether players can use ping mode on this server */
    public boolean isPingModeAvailable() {
        return pingModeConfig.isEnabled() && pingModeConfig.hasThresholds();
    }

    // AFK

    private void checkAfk() {
        final PluginConfig config = getPluginConfig();
        if (!config.isAfkChunkLimiterEnabled()) return;

        for (final Player player : Bukkit.getOnlinePlayers()) {
            if (!stateManager.isIdle(player, config.getAfkTime())) continue;

            runForPlayer(player, () -> {
                if (config.doSpectatorsBypassAfk() && player.getGameMode() == GameMode.SPECTATOR) return;
                if (player.hasPermission("pvdc.bypass-afk")) return;
                setAfk(player);
            });
        }
    }

    /** Marks a player as AFK and restricts their view distance. */
    public void setAfk(Player player) {
        stateManager.markAfk(player);
        final int distance = ViewDistanceUtility.recalculate(player).viewDistance();
        MessageProcessor.processMessage("afk", MessageType.INFO, player, "chunks", distance);
    }

    /** Records activity, restoring the player's view distance if they were AFK. */
    public void updateLastMoved(Player player) {
        if (!stateManager.markActive(player)) return;

        ViewDistanceUtility.recalculate(player);
        MessageProcessor.processMessage("afk-return", MessageType.SUCCESS, player);
    }

    // Shared helpers

    /**
     * Runs something on the thread that owns a player. It runs immediately if that is the current thread, and doesn't
     * run at all if the player leaves first.
     */
    public void runForPlayer(Player player, Runnable action) {
        if (foliaLib.getScheduler().isOwnedByCurrentRegion(player)) {
            action.run();
        } else {
            foliaLib.getScheduler().runAtEntity(player, task -> {
                if (player.isOnline()) action.run();
            });
        }
    }

    private void recalculateEveryone() {
        for (final Player player : Bukkit.getOnlinePlayers()) {
            runForPlayer(player, () -> ViewDistanceUtility.recalculate(player));
        }
    }

    public PluginConfig getPluginConfig() {
        return pluginConfig;
    }

    public FileConfiguration getMessagesConfig() {
        return messagesConfig;
    }

    public PerformanceModeConfig getDynamicModeConfig() {
        return dynamicModeConfig;
    }

    public PerformanceModeConfig getPingModeConfig() {
        return pingModeConfig;
    }

    public PlayerStateManager getStateManager() {
        return stateManager;
    }

    public FoliaLib getFoliaLib() {
        return foliaLib;
    }
}
