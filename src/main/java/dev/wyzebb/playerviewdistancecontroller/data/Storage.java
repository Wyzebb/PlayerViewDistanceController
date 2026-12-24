package dev.wyzebb.playerviewdistancecontroller.data;

import dev.wyzebb.playerviewdistancecontroller.Database;
import dev.wyzebb.playerviewdistancecontroller.models.WorldDataRow;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/**
 * Reads and writes saved player data.
 * Online players are always read from memory. Changes are applied to memory immediately and saved in the background.
 */
public final class Storage {
    /** World key used for data that isn't specific to one world. */
    public static final String DEFAULT_WORLD = "DEFAULT";

    private static final long PRELOAD_EXPIRY_MILLIS = 60_000;

    private record Preloaded(PlayerData data, long loadedAt) {
    }

    private static final Map<UUID, PlayerData> ONLINE = new ConcurrentHashMap<>();
    private static final Map<UUID, Preloaded> PRELOADED = new ConcurrentHashMap<>();

    private Storage() {
        throw new UnsupportedOperationException("Utility class");
    }

    /** Loads a player's data while they are logging in, so that the server thread doesn't wait for the database. */
    public static void preload(UUID playerId) {
        if (!Database.getInstance().isSaving()) return;

        // Not everyone who starts logging in ends up joining
        final long now = System.currentTimeMillis();
        PRELOADED.values().removeIf(preloaded -> now - preloaded.loadedAt() > PRELOAD_EXPIRY_MILLIS);

        try {
            PRELOADED.put(playerId, new Preloaded(Database.getInstance().loadPlayer(playerId), now));
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Could not preload data for " + playerId, e);
        }
    }

    /** Builds a player's data from what was saved. */
    public static PlayerData createData(boolean pingMode, List<WorldDataRow> rows) {
        final PlayerData data = new PlayerData();
        data.setPingMode(pingMode);
        for (final WorldDataRow row : rows) {
            data.put(row.world(), new PlayerData.Distances(row.vd(), row.vdAdmin()));
        }
        return data;
    }

    /** Starts keeping a joining player's data in memory. */
    public static void onJoin(Player player) {
        final UUID playerId = player.getUniqueId();
        final Preloaded preloaded = PRELOADED.remove(playerId);

        if (!Database.getInstance().isSaving()) {
            ONLINE.put(playerId, new PlayerData());
            return;
        }

        if (preloaded != null) {
            ONLINE.put(playerId, preloaded.data());
        } else {
            try {
                ONLINE.put(playerId, Database.getInstance().loadPlayer(playerId));
            } catch (SQLException e) {
                // The player isn't put in memory, so their saved data can't be overwritten with defaults
                plugin.getLogger().log(Level.SEVERE, "Could not load data for " + player.getName(), e);
                return;
            }
        }

        Database.getInstance().createUser(playerId);
    }

    /** Stops keeping a player's data in memory. */
    public static void onQuit(Player player) {
        ONLINE.remove(player.getUniqueId());
    }

    /** @return the key a player's current data is saved under */
    public static String getWorldKey(OfflinePlayer player) {
        final Player online = player.getPlayer();
        return online != null && plugin.getPluginConfig().isWorldIndependent()
                ? online.getWorld().getUID().toString()
                : DEFAULT_WORLD;
    }

    /** @return whether anything is known about a player who may never have joined this server */
    public static boolean isKnown(UUID playerId) {
        if (!Database.getInstance().isSaving()) return false;
        try {
            return Database.getInstance().userExists(playerId);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not look up " + playerId, e);
            return false;
        }
    }

    /** @return the player's own preference for a world, or 0 if unset */
    public static int getChunks(OfflinePlayer player, String world) {
        return read(player).get(world).chunks();
    }

    /** @return the distance an admin set for a world, or 0 if unset */
    public static int getAdminChunks(OfflinePlayer player, String world) {
        return read(player).get(world).adminChunks();
    }

    public static boolean isPingMode(OfflinePlayer player) {
        return read(player).isPingMode();
    }

    /** Sets the player's own preference for a world, where 0 clears it. */
    public static void setChunks(OfflinePlayer player, String world, int chunks) {
        final PlayerData data = edit(player);
        if (data == null) return;
        put(player, data, world, new PlayerData.Distances(chunks, data.get(world).adminChunks()));
    }

    /** Sets the distance chosen by an admin for a world, where 0 clears it. */
    public static void setAdminChunks(OfflinePlayer player, String world, int chunks) {
        final PlayerData data = edit(player);
        if (data == null) return;
        put(player, data, world, new PlayerData.Distances(data.get(world).chunks(), chunks));
    }

    public static void setPingMode(OfflinePlayer player, boolean pingMode) {
        final PlayerData data = edit(player);
        if (data == null) return;
        data.setPingMode(pingMode);
        if (Database.getInstance().isSaving()) {
            Database.getInstance().savePingMode(player.getUniqueId(), pingMode);
        }
    }

    /** Sets every world to a preference with nothing set by an admin, and turns ping mode off. */
    public static void reset(OfflinePlayer player, int chunks) {
        final PlayerData data = edit(player);
        if (data == null) return;

        final PlayerData.Distances distances = new PlayerData.Distances(chunks, 0);
        put(player, data, DEFAULT_WORLD, distances);
        for (final String world : data.worldKeys()) {
            put(player, data, world, distances);
        }
        setPingMode(player, false);
    }

    /** Gets the rows saved for a player, waiting for the database. */
    public static List<WorldDataRow> getRows(OfflinePlayer player) throws SQLException {
        if (!Database.getInstance().isSaving()) return List.of();
        return Database.getInstance().loadRows(player.getUniqueId());
    }

    private static void put(OfflinePlayer player, PlayerData data, String world, PlayerData.Distances distances) {
        data.put(world, distances);
        if (Database.getInstance().isSaving()) {
            Database.getInstance().saveDistances(player.getUniqueId(), world, distances);
        }
    }

    private static PlayerData read(OfflinePlayer player) {
        final PlayerData data = load(player);
        return data != null ? data : new PlayerData();
    }

    /** Gets data to change, or null if it couldn't be loaded and so must not be overwritten. */
    private static PlayerData edit(OfflinePlayer player) {
        PRELOADED.remove(player.getUniqueId());
        final PlayerData data = load(player);
        if (data == null) {
            plugin.getLogger().severe("Did not change the saved data of " + player.getUniqueId() + " because it could not be loaded");
        }
        return data;
    }

    private static PlayerData load(OfflinePlayer player) {
        final PlayerData online = ONLINE.get(player.getUniqueId());
        if (online != null) return online;

        // An online player only gets here if loading failed when they joined, and trying again could freeze the server
        if (player.isOnline()) return null;
        if (!Database.getInstance().isSaving()) return new PlayerData();

        try {
            return Database.getInstance().loadPlayer(player.getUniqueId());
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not load data for " + player.getUniqueId(), e);
            return null;
        }
    }
}
