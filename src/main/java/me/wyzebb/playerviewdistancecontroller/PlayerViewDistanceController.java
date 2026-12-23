package me.wyzebb.playerviewdistancecontroller;

import com.tchristofferson.configupdater.ConfigUpdater;
import com.tcoded.folialib.FoliaLib;
import com.tcoded.folialib.wrapper.task.WrappedTask;
import me.wyzebb.playerviewdistancecontroller.commands.CommandManager;
import me.wyzebb.playerviewdistancecontroller.config.PluginConfig;
import me.wyzebb.playerviewdistancecontroller.data.ViewDistanceCalculationContext;
import me.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import me.wyzebb.playerviewdistancecontroller.integrations.ClientViewDistanceTracker;
import me.wyzebb.playerviewdistancecontroller.integrations.IntegrationManager;
import me.wyzebb.playerviewdistancecontroller.integrations.PlaceholderAPIExpansion;
import me.wyzebb.playerviewdistancecontroller.lang.MessageType;
import me.wyzebb.playerviewdistancecontroller.listeners.*;
import me.wyzebb.playerviewdistancecontroller.utility.*;
import me.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import me.wyzebb.playerviewdistancecontroller.state.PlayerState;
import me.wyzebb.playerviewdistancecontroller.state.PlayerStateManager;
import net.luckperms.api.LuckPerms;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.UUID;

public final class PlayerViewDistanceController extends JavaPlugin {
    public static PlayerViewDistanceController plugin;

    private PlayerStateManager stateManager;

    private FileConfiguration pingOptimiserConfig;
    private FileConfiguration dynamicModeConfig;

    private final FoliaLib foliaLib = new FoliaLib(this);

    private FileConfiguration messagesConfig;

    public static boolean luckPermsDetected = false;

    public static boolean dynamicModeEnabled = false;
    public static int dynamicReducedChunks = 0;

    public static boolean pingModeDisabled = true;

    private PluginConfig pluginConfig;
    private long dynamicTaskGeneration;
    private long pingTaskGeneration;
    private WrappedTask dynamicTask;
    private WrappedTask pingTask;
    /** Performs the onEnable operation.
    */

    @Override
    public void onEnable() {
        getLogger().info("Plugin started!");
        plugin = this;

        // Config
        saveDefaultConfig();

        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }

        File configFile = new File(getDataFolder(), "config.yml");
        File dynamicConfigFile = new File(getDataFolder(), "dynamic-mode.yml");
        File pingConfigFile = new File(getDataFolder(), "ping-mode.yml");
        File messagesFile = new File(getDataFolder(), "messages.yml");

        try {
            if (!dynamicConfigFile.exists()) saveResource("dynamic-mode.yml", false);
            if (!pingConfigFile.exists()) saveResource("ping-mode.yml", false);
            prepareMessagesFile(messagesFile);
            ConfigUpdater.update(plugin, "config.yml", configFile);
            ConfigUpdater.update(plugin, "dynamic-mode.yml", dynamicConfigFile, "mspt");
            ConfigUpdater.update(plugin, "ping-mode.yml", pingConfigFile, "pings");
            ConfigUpdater.update(plugin, "messages.yml", messagesFile);
        } catch (Exception e) {
            getLogger().severe("Failed to update configuration files: " + e.getMessage());
            e.printStackTrace();
        }

        reloadConfig();

        dynamicModeConfig = YamlConfiguration.loadConfiguration(dynamicConfigFile);
        pingOptimiserConfig = YamlConfiguration.loadConfiguration(pingConfigFile);

        dynamicModeEnabled = dynamicModeConfig.getBoolean("enabled");

        this.pluginConfig = new PluginConfig(getConfig());

        // Initialize state manager
        stateManager = new PlayerStateManager(this);


        int pluginId = 24498;
        Metrics metrics = new Metrics(this, pluginId);
        metrics.addCustomChart(new SimplePie("message_file", () -> "messages.yml"));

        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);

        // Database init
        Database.getInstance().load();

        luckPermsDetected = IntegrationManager.initialLuckPermsCheck();

        if (luckPermsDetected) {
            LuckPerms luckPerms;
            try {
                luckPerms = getServer().getServicesManager().load(LuckPerms.class);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            new LuckPermsListeners(luckPerms).register();
        }

        // Register listeners
        getServer().getPluginManager().registerEvents(new UpdateVDListeners(), this);
        getServer().getPluginManager().registerEvents(new AFKListeners(), this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);

        // Register commands and tab completer
        Objects.requireNonNull(getCommand("pvdc")).setExecutor(new CommandManager());
        Objects.requireNonNull(getCommand("pvdc")).setTabCompleter(new CommandManager());

        // Check for updates if enabled in the config
        if (getPluginConfig().isUpdateCheckerEnabled()) {
            UpdateChecker updateChecker = new UpdateChecker();
            Thread updateCheck = new Thread(updateChecker, "Update Check Thread");
            updateCheck.start();
        }

        // Start AFK checker if enabled in the config
        if (getPluginConfig().isAfkChunkLimiterEnabled()) {
            scheduleAfkChecker();
        }

        if (getPingOptimiserConfig().getBoolean("enabled")) {
            startPingOptimiser();
            plugin.getLogger().warning("Ping mode enabled");
        } else {
            plugin.getLogger().warning("Ping mode disabled");
        }

        if (getDynamicModeConfig().getBoolean("enabled")) {
            startDynamicMode();
            plugin.getLogger().warning("Dynamic mode enabled");
        } else {
            plugin.getLogger().warning("Dynamic mode disabled");
        }

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            plugin.getLogger().info("Enabling PlaceholderAPI Hook");
            PlaceholderAPIExpansion.registerHook();
        }

        // Initialize client view distance tracking with PacketEvents
        try {
            ClientViewDistanceTracker.initialize();
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to initialize client view distance tracking: " + e.getMessage());
        }
    }

    /** Returns the getPingOptimiserConfig value.
     * @return the result of this operation
     */
    public FileConfiguration getPingOptimiserConfig() {
        return this.pingOptimiserConfig;
    }

    /** Returns the getDynamicModeConfig value.
     * @return the result of this operation
     */
    public FileConfiguration getDynamicModeConfig() {
        return this.dynamicModeConfig;
    }

    /** Returns the getStateManager value.
     * @return the result of this operation
     */
    public PlayerStateManager getStateManager() {
        return stateManager;
    }

    /** Returns the getFoliaLib value.
     * @return the result of this operation
     */
    public FoliaLib getFoliaLib() {
        return foliaLib;
    }


    /** Performs the updateLastMoved operation.
     * @param player parameter used by this operation
     */
    public void updateLastMoved(Player player) {
        final UUID playerId = player.getUniqueId();

        // Update activity in state manager
        PlayerState previousState = stateManager.getPlayerState(playerId);
        stateManager.updatePlayerActivity(player);
        PlayerState currentState = stateManager.getPlayerState(playerId);

        // Handle state-based actions
        if (previousState == PlayerState.AFK && currentState == PlayerState.RETURNING_FROM_AFK) {
            // Player is returning from AFK
            MessageProcessor.processMessage("afk-return", MessageType.SUCCESS, 0, player);

            // Apply any pending client view distance changes
            ClientViewDistanceTracker.applyPendingClientViewDistance(player);

            // Recalculate view distance with new state using factory
            ViewDistanceCalculationContext context = ViewDistanceContextFactory.createReturnFromAfkContext(player);

            ViewDistanceUtility.applyOptimalViewDistance(context);

            // Complete transition to ACTIVE state
            foliaLib.getScheduler().runLater(() -> {
                if (player.isOnline()) {
                    stateManager.transitionState(player, PlayerState.ACTIVE);
                }
            }, 1L); // Next tick
        }
    }

    private void scheduleAfkChecker() {
        foliaLib.getScheduler().runTimer(this::checkAfk, 0, 20);
    }

    private void startPingOptimiser() {
        cancelPingTask();
        final long generation = ++pingTaskGeneration;
        pingModeDisabled = false;
        long interval = Math.max(1, getPingOptimiserConfig().getLong("interval", 20));
        pingTask = foliaLib.getScheduler().runTimer(() -> { if (generation == pingTaskGeneration && !pingModeDisabled) PingModeHandler.optimisePingPerPlayer(); }, 0, interval);
    }

    /** Performs the startDynamicMode operation.
     */
    public void startDynamicMode() {
        cancelDynamicTask();
        final long generation = ++dynamicTaskGeneration;
        DynamicModeHandler.checkServerMSPT();
        long interval = Math.max(1, getDynamicModeConfig().getLong("interval", 20));
        dynamicTask = foliaLib.getScheduler().runTimer(() -> { if (generation == dynamicTaskGeneration && dynamicModeEnabled) DynamicModeHandler.checkServerMSPT(); }, 0, interval);
    }

    private void cancelDynamicTask() {
        dynamicTaskGeneration++;
        if (dynamicTask != null) { dynamicTask.cancel(); dynamicTask = null; }
    }

    private void cancelPingTask() {
        pingTaskGeneration++;
        if (pingTask != null) { pingTask.cancel(); pingTask = null; }
    }

    /** Performs the stopDynamicMode operation.
     */
    public void stopDynamicMode() {
        cancelDynamicTask();
        for (Player player: Bukkit.getOnlinePlayers()) {
            // Build context for stopping dynamic mode using factory
            ViewDistanceCalculationContext context = ViewDistanceContextFactory.createStopDynamicModeContext(player);

            ViewDistanceUtility.applyOptimalViewDistance(context);
        }
    }

    /** Performs the stopPingMode operation.
     */
    public void stopPingMode() {
        cancelPingTask();
        pingModeDisabled = true;
        for (Player player: Bukkit.getOnlinePlayers()) {
            // Build context for stopping ping mode using factory
            ViewDistanceCalculationContext context = ViewDistanceContextFactory.createStopPingModeContext(player);

            ViewDistanceUtility.applyOptimalViewDistance(context);
        }
    }

    private void checkAfk() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (getPluginConfig().canSpectatorsAfk() && player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }

            // Check if player should be marked as AFK
            if (stateManager.shouldMarkAsAfk(player)) {
                // Transition to AFK state
                stateManager.transitionState(player, PlayerState.AFK);

                // Calculate and apply AFK view distance
                int afkChunks = 0;
                if (!plugin.getPluginConfig().isVoidAfkEnabled()) {
                    afkChunks = ClampAmountUtility.clampChunkValue(plugin.getPluginConfig().getAfkChunks());
                }

                // Build context for AFK transition using factory
                ViewDistanceCalculationContext context = ViewDistanceContextFactory.createAfkContext(player, afkChunks);

                ViewDistanceUtility.ViewDistanceResult result = ViewDistanceUtility.applyOptimalViewDistance(context);
                int appliedAfkChunks = result.viewDistance();

                MessageProcessor.processMessage("afk", MessageType.INFO, appliedAfkChunks, player);
            }
        }
    }
    /** Performs the onDisable operation.
    */

    @Override
    public void onDisable() {
        // Cleanup client view distance tracking
        ClientViewDistanceTracker.shutdown();

        // Cleanup state manager
        if (stateManager != null) {
            stateManager.clearAllStates();
        }

        File dynamicModeConfigFile = new File(getDataFolder(), "dynamic-mode.yml");
        YamlConfiguration dynamicConfig = YamlConfiguration.loadConfiguration(dynamicModeConfigFile);
        dynamicConfig.set("enabled", dynamicModeEnabled);

        try {
            dynamicConfig.save(dynamicModeConfigFile);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        // Database init
        Database.getInstance().close();

        getLogger().info("Plugin shut down!");
    }

    /** Returns the getPluginConfig value.
     * @return the result of this operation
     */
    /** Returns the loaded message configuration. */
    public FileConfiguration getMessagesConfig() { return messagesConfig; }

    public PluginConfig getPluginConfig() {
        return pluginConfig;
    }

    /** Reloads the plugin's configuration files and refreshes config-backed services. */
    public void reloadPluginConfiguration() {
        reloadConfig();
        pluginConfig = new PluginConfig(getConfig());
        File dynamicFile = new File(getDataFolder(), "dynamic-mode.yml");
        File pingFile = new File(getDataFolder(), "ping-mode.yml");
        dynamicModeConfig = YamlConfiguration.loadConfiguration(dynamicFile);
        pingOptimiserConfig = YamlConfiguration.loadConfiguration(pingFile);
        dynamicModeEnabled = dynamicModeConfig.getBoolean("enabled", false);
        if (dynamicModeEnabled) startDynamicMode(); else stopDynamicMode();
        if (pingOptimiserConfig.getBoolean("enabled", false)) startPingOptimiser(); else stopPingMode();
        messagesConfig = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "messages.yml"));
        MessageProcessor.loadColors();
        getServer().getPluginManager().callEvent(new me.wyzebb.playerviewdistancecontroller.events.PVDCReloadEvent());
    }

    private void prepareMessagesFile(File messagesFile) throws IOException {
        if (messagesFile.exists()) return;
        final File legacyFile = new File(getDataFolder(), "lang/en_US.yml");
        if (legacyFile.isFile()) {
            Files.copy(legacyFile.toPath(), messagesFile.toPath());
            getLogger().info("Migrated lang/en_US.yml to messages.yml");
        } else {
            saveResource("messages.yml", false);
        }
    }
}
