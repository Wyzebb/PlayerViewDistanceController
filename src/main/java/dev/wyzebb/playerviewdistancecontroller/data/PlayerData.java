package dev.wyzebb.playerviewdistancecontroller.data;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory copy of everything saved for one player. */
public final class PlayerData {
    /**
     * View distances for one world, where 0 means unset.
     *
     * @param chunks the player's own preference
     * @param adminChunks distance set by an admin
     */
    public record Distances(int chunks, int adminChunks) {
        static final Distances UNSET = new Distances(0, 0);
    }

    private final Map<String, Distances> worlds = new ConcurrentHashMap<>();
    private volatile boolean pingMode;

    /** Gets a world's distances, falling back to the ones saved for all worlds. */
    Distances get(String world) {
        final Distances distances = worlds.get(world);
        return distances != null ? distances : worlds.getOrDefault(Storage.DEFAULT_WORLD, Distances.UNSET);
    }

    void put(String world, Distances distances) {
        worlds.put(world, distances);
    }

    Iterable<String> worldKeys() {
        return worlds.keySet();
    }

    boolean isPingMode() {
        return pingMode;
    }

    void setPingMode(boolean pingMode) {
        this.pingMode = pingMode;
    }
}
