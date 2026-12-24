package dev.wyzebb.playerviewdistancecontroller.listeners;

import com.destroystokyo.paper.event.player.PlayerClientOptionsChangeEvent;
import dev.wyzebb.playerviewdistancecontroller.config.PluginConfig;
import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.data.ViewDistanceCalculationContext;
import dev.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import dev.wyzebb.playerviewdistancecontroller.utility.ClampAmountUtility;
import dev.wyzebb.playerviewdistancecontroller.utility.UpdateChecker;
import dev.wyzebb.playerviewdistancecontroller.utility.ViewDistanceUtility;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class UpdateVDListeners implements Listener {
    private static final long AFK_ON_JOIN_DELAY_TICKS = 10;

    @EventHandler(priority = EventPriority.MONITOR)
    private void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            Storage.preload(event.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onPlayerJoin(PlayerJoinEvent event) {
        final Player player = event.getPlayer();

        Storage.onJoin(player);
        plugin.getStateManager().onPlayerJoin(player);

        final ViewDistanceCalculationContext context = ViewDistanceContextFactory.createStandardContext(player);
        sendJoinMessage(context, ViewDistanceUtility.applyOptimalViewDistance(context).viewDistance());

        if (plugin.getPluginConfig().isAfkOnJoinEnabled()) {
            plugin.getFoliaLib().getScheduler().runAtEntityLater(player, () -> {
                if (player.isOnline() && !player.hasPermission("pvdc.bypass-afk")) plugin.setAfk(player);
            }, AFK_ON_JOIN_DELAY_TICKS);
        }

        if (player.isOp()) sendUpdateMessage(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onPlayerQuit(PlayerQuitEvent event) {
        plugin.onPlayerQuit(event.getPlayer());
        Storage.onQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onWorldChange(PlayerChangedWorldEvent event) {
        updateForWorld(event.getPlayer());
    }

    /** Updates a player who has changed world, if that is enabled. */
    static void updateForWorld(Player player) {
        final PluginConfig config = plugin.getPluginConfig();
        if (!config.recalculateViewDistanceOnWorldChange()) return;

        final ViewDistanceCalculationContext context = ViewDistanceContextFactory.createStandardContext(player);
        final int distance = ViewDistanceUtility.applyOptimalViewDistance(context).viewDistance();

        if (canIncrease(context, distance)) {
            sendNotMaxMessage(context, distance);
        } else if (config.msgOnWorldChange()) {
            MessageProcessor.processMessage("target-view-distance-change", MessageType.INFO, player, "chunks", distance);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private void onClientOptionsChange(PlayerClientOptionsChangeEvent event) {
        final Player player = event.getPlayer();

        // Clients also send their options before joining, when there is nothing to update yet
        if (!event.hasViewDistanceChanged() || !player.isOnline() || !plugin.getPluginConfig().useClientViewDistance()) return;

        // The event happens before the player's own value is updated
        ViewDistanceUtility.applyOptimalViewDistance(ViewDistanceContextFactory.createCustomContext(player)
                .withClientDistance(event.getViewDistance())
                .build());
    }

    private static void sendJoinMessage(ViewDistanceCalculationContext context, int distance) {
        final PluginConfig config = plugin.getPluginConfig();
        if (!config.msgOnJoin() || config.isAfkOnJoinEnabled()) return;

        final boolean isDefaultOrMax = distance == context.getDefaultDistance()
                || distance >= ClampAmountUtility.clampChunkValue(ClampAmountUtility.getMaxPossible());

        if (isDefaultOrMax && config.msgOnJoinMax()) {
            sendJoinMessage(context.getPlayer(), distance);
        } else if (config.msgOnJoinMaxView() && canIncrease(context, distance)) {
            sendNotMaxMessage(context, distance);
        } else if (!isDefaultOrMax) {
            sendJoinMessage(context.getPlayer(), distance);
        }
    }

    private static void sendJoinMessage(Player player, int distance) {
        MessageProcessor.processMessage("join", MessageType.INFO, player, "chunks", distance);
    }

    private static void sendNotMaxMessage(ViewDistanceCalculationContext context, int distance) {
        MessageProcessor.processMessage("not-max", MessageType.INFO, context.getPlayer(),
                "chunks", distance, "maxChunks", context.getPermissionMaxDistance());
    }

    /** Checks whether the player could raise their view distance with /pvdc. */
    private static boolean canIncrease(ViewDistanceCalculationContext context, int distance) {
        return distance < context.getPermissionMaxDistance()
                && context.getAdminDistance() <= 0
                && context.getPlayer().hasPermission("pvdc.set-self");
    }

    private static void sendUpdateMessage(Player player) {
        if (!plugin.getPluginConfig().isUpdateCheckerEnabled()) return;

        if (UpdateChecker.isExperimental()) {
            player.sendMessage(MiniMessage.miniMessage().deserialize("<yellow><b>(!)</b> You are using an experimental version of PVDC. Proceed with caution!</yellow>"));
        } else if (UpdateChecker.isUpdateAvailable()) {
            player.sendMessage(MiniMessage.miniMessage().deserialize("<yellow><b>(!)</b> <click:open_url:'https://modrinth.com/plugin/pvdc'><hover:show_text:'<green>Click to go to the plugin page</green>'>PVDC update available: <b><red>v" + UpdateChecker.getPluginVersion() + "</red> -> <green>v" + UpdateChecker.getLatestVersion() + "</green></b></hover></click></yellow>"));
        }
    }
}
