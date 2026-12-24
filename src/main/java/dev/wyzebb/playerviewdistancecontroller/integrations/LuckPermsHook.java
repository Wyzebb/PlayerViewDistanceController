package dev.wyzebb.playerviewdistancecontroller.integrations;

import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import dev.wyzebb.playerviewdistancecontroller.utility.ViewDistanceUtility;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.event.node.NodeMutateEvent;
import net.luckperms.api.event.user.UserDataRecalculateEvent;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.query.QueryOptions;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Reads maximum distances from LuckPerms. Only load this class when LuckPerms is enabled. */
final class LuckPermsHook {
    // Matches permissions like pvdc.maxdistance.7
    private static final Pattern MAX_DISTANCE = Pattern.compile("pvdc\\.maxdistance\\.(\\d{1,4})");
    private static final long UPDATE_DELAY_TICKS = 30;

    private final LuckPerms api;
    private final Set<UUID> pendingUpdates = ConcurrentHashMap.newKeySet();

    private LuckPermsHook(LuckPerms api) {
        this.api = api;
    }

    static LuckPermsHook create() {
        final LuckPermsHook hook = new LuckPermsHook(LuckPermsProvider.get());

        // Covers a player's own permissions, joining or leaving groups, and promotions
        hook.api.getEventBus().subscribe(plugin, UserDataRecalculateEvent.class,
                event -> hook.scheduleUpdate(Bukkit.getPlayer(event.getUser().getUniqueId())));

        // Covers changes to groups
        hook.api.getEventBus().subscribe(plugin, NodeMutateEvent.class, event -> {
            if (event.isGroup()) Bukkit.getOnlinePlayers().forEach(hook::scheduleUpdate);
        });
        return hook;
    }

    /** Updates a player shortly, so that several permission changes in a row only cause one update. */
    private void scheduleUpdate(Player player) {
        if (player == null || !plugin.isEnabled() || !pendingUpdates.add(player.getUniqueId())) return;

        plugin.getFoliaLib().getScheduler().runLater(() -> {
            pendingUpdates.remove(player.getUniqueId());
            plugin.runForPlayer(player, () -> {
                final ViewDistanceUtility.ViewDistanceResult result = ViewDistanceUtility.recalculate(player);
                if (result.wasChanged()) {
                    MessageProcessor.processMessage("target-view-distance-change", MessageType.INFO, player,
                            "chunks", result.viewDistance());
                }
            });
        }, UPDATE_DELAY_TICKS);
    }

    /** @return the highest maximum distance that applies to the player where they are, or 0 if there is none */
    int getMaxDistance(OfflinePlayer player) {
        final Player online = player.getPlayer();
        final User user = getUser(player.getUniqueId());
        if (user == null) return 0;

        // Offline players aren't in a world, so only the server's own contexts apply to them
        final QueryOptions options = online != null
                ? api.getContextManager().getQueryOptions(online)
                : api.getContextManager().getStaticQueryOptions();

        int max = 0;
        int worldMax = 0;
        for (final Node node : user.resolveInheritedNodes(options)) {
            final Matcher matcher = MAX_DISTANCE.matcher(node.getKey());
            if (!node.getValue() || !matcher.matches()) continue;

            final int distance = Integer.parseInt(matcher.group(1));
            if (node.getContexts().containsKey("world")) {
                worldMax = Math.max(worldMax, distance);
            } else {
                max = Math.max(max, distance);
            }
        }

        // A maximum for the player's world replaces their normal one, even if it is lower
        return worldMax > 0 ? worldMax : max;
    }

    private User getUser(UUID playerId) {
        final User loaded = api.getUserManager().getUser(playerId);
        if (loaded != null) return loaded;

        try {
            return api.getUserManager().loadUser(playerId).get(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            plugin.getLogger().warning("Could not load LuckPerms data for " + playerId + ": " + e);
            return null;
        }
    }
}
