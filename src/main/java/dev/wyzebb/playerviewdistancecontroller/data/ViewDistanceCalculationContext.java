package dev.wyzebb.playerviewdistancecontroller.data;

import org.bukkit.entity.Player;

/**
 * Everything needed to calculate a player's view distance. Use {@link ViewDistanceContextFactory} to create one from
 * the player's current settings.
 */
public final class ViewDistanceCalculationContext {
    private final Player player;
    private final boolean afk;
    private final int defaultDistance;
    private final int savedDistance;
    private final int adminDistance;
    private final int permissionMaxDistance;
    private final int clientDistance;
    private final boolean dynamicMode;
    private final int dynamicReduction;
    private final boolean pingMode;
    private final int pingReduction;

    private ViewDistanceCalculationContext(Builder builder) {
        this.player = builder.player;
        this.afk = builder.afk;
        this.defaultDistance = builder.defaultDistance;
        this.savedDistance = builder.savedDistance;
        this.adminDistance = builder.adminDistance;
        this.permissionMaxDistance = builder.permissionMaxDistance;
        this.clientDistance = builder.clientDistance;
        this.dynamicMode = builder.dynamicMode;
        this.dynamicReduction = builder.dynamicReduction;
        this.pingMode = builder.pingMode;
        this.pingReduction = builder.pingReduction;
    }

    /** @return player whose distance is being calculated */
    public Player getPlayer() { return player; }
    /** @return whether the AFK distance applies */
    public boolean isAfk() { return afk; }
    /** @return distance used when nothing is saved */
    public int getDefaultDistance() { return defaultDistance; }
    /** @return the player's own preference, or 0 if unset */
    public int getSavedDistance() { return savedDistance; }
    /** @return distance set by an admin, or 0 if unset */
    public int getAdminDistance() { return adminDistance; }
    /** @return maximum distance from permissions */
    public int getPermissionMaxDistance() { return permissionMaxDistance; }
    /** @return the client's own setting, or 0 if it shouldn't be used */
    public int getClientDistance() { return clientDistance; }
    /** @return whether dynamic mode affects this player */
    public boolean isDynamicMode() { return dynamicMode; }
    /** @return number of chunks removed by dynamic mode */
    public int getDynamicReduction() { return dynamicReduction; }
    /** @return whether ping mode affects this player */
    public boolean isPingMode() { return pingMode; }
    /** @return number of chunks removed by ping mode */
    public int getPingReduction() { return pingReduction; }

    /**
     * Gets the distance before the client setting, AFK and performance modes are considered.
     * A distance set by an admin overrides both the player's preference and their permissions.
     */
    public int getPreferredDistance() {
        if (adminDistance > 0) return adminDistance;
        return Math.min(savedDistance > 0 ? savedDistance : defaultDistance, permissionMaxDistance);
    }

    /** Creates a builder for a player with no limits. */
    public static Builder builder(Player player) {
        return new Builder(player);
    }

    public static final class Builder {
        private final Player player;
        private boolean afk;
        private int defaultDistance = 32;
        private int savedDistance;
        private int adminDistance;
        private int permissionMaxDistance = 32;
        private int clientDistance;
        private boolean dynamicMode;
        private int dynamicReduction;
        private boolean pingMode;
        private int pingReduction;

        private Builder(Player player) {
            this.player = player;
        }

        /** Sets whether the AFK distance applies. */
        public Builder withAfk(boolean afk) {
            this.afk = afk;
            return this;
        }

        /** Sets the distance used when nothing is saved. */
        public Builder withDefaultDistance(int distance) {
            this.defaultDistance = distance;
            return this;
        }

        /** Sets the player's own preference, or 0 for none. */
        public Builder withSavedDistance(int distance) {
            this.savedDistance = distance;
            return this;
        }

        /** Sets the distance chosen by an admin, or 0 for none. */
        public Builder withAdminDistance(int distance) {
            this.adminDistance = distance;
            return this;
        }

        /** Sets the maximum distance from permissions. */
        public Builder withPermissionMaxDistance(int distance) {
            this.permissionMaxDistance = distance;
            return this;
        }

        /** Sets the client's own setting, or 0 to ignore it. */
        public Builder withClientDistance(int distance) {
            this.clientDistance = distance;
            return this;
        }

        /** Sets whether dynamic mode affects the player and how many chunks it removes. */
        public Builder withDynamicMode(boolean enabled, int reduction) {
            this.dynamicMode = enabled;
            this.dynamicReduction = reduction;
            return this;
        }

        /** Sets whether ping mode affects the player and how many chunks it removes. */
        public Builder withPingMode(boolean enabled, int reduction) {
            this.pingMode = enabled;
            this.pingReduction = reduction;
            return this;
        }

        public ViewDistanceCalculationContext build() {
            return new ViewDistanceCalculationContext(this);
        }
    }
}
