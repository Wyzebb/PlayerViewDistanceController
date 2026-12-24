package dev.wyzebb.playerviewdistancecontroller.state;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Tracks when online players were last active and which of them are AFK. */
public class PlayerStateManager {

    private static final class PlayerActivity {
        private volatile PlayerState state = PlayerState.ACTIVE;
        private volatile long lastActivityTime = System.currentTimeMillis();
    }

    private final Map<UUID, PlayerActivity> players = new ConcurrentHashMap<>();

    public void onPlayerJoin(Player player) {
        players.put(player.getUniqueId(), new PlayerActivity());
    }

    public void onPlayerQuit(Player player) {
        players.remove(player.getUniqueId());
    }

    /** @return the player's state, or ACTIVE if they aren't online */
    public PlayerState getPlayerState(UUID playerId) {
        final PlayerActivity activity = players.get(playerId);
        return activity != null ? activity.state : PlayerState.ACTIVE;
    }

    /**
     * Records that a player did something.
     *
     * @return whether they were AFK until now
     */
    public boolean markActive(Player player) {
        final PlayerActivity activity = players.get(player.getUniqueId());
        if (activity == null) return false;

        activity.lastActivityTime = System.currentTimeMillis();
        if (activity.state != PlayerState.AFK) return false;

        activity.state = PlayerState.ACTIVE;
        return true;
    }

    public void markAfk(Player player) {
        final PlayerActivity activity = players.get(player.getUniqueId());
        if (activity != null) activity.state = PlayerState.AFK;
    }

    /** @return whether an active player hasn't done anything for longer than the timeout */
    public boolean isIdle(Player player, int timeoutSeconds) {
        final PlayerActivity activity = players.get(player.getUniqueId());
        return activity != null
                && activity.state == PlayerState.ACTIVE
                && System.currentTimeMillis() - activity.lastActivityTime > timeoutSeconds * 1000L;
    }
}
