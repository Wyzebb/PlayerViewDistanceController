package me.wyzebb.playerviewdistancecontroller.data;

import me.wyzebb.playerviewdistancecontroller.state.PlayerState;
import org.bukkit.entity.Player;

/**
 * Context object containing all data needed for view distance calculations.
 */
public class ViewDistanceCalculationContext {
    
    private final Player player;
    private final PlayerState playerState;
    private final int baseViewDistance;
    private final int savedViewDistance;
    private final int savedOthersDistance;
    private final boolean isPingModeEnabled;
    private final boolean isDynamicModeEnabled;
    private final int dynamicReduction;
    private final int permissionMaxDistance;
    private final int clientPreferredDistance;
    private final boolean isBedrockPlayer;
    private final boolean isLuckPermsEvent;
    private final boolean sendNoMessages;
    private final boolean isWorldChange;
    private final boolean isSelfChange;
    private final boolean isJoin;

    private ViewDistanceCalculationContext(Builder builder) {
        this.player = builder.player;
        this.playerState = builder.playerState;
        this.baseViewDistance = builder.baseViewDistance;
        this.savedViewDistance = builder.savedViewDistance;
        this.savedOthersDistance = builder.savedOthersDistance;
        this.isPingModeEnabled = builder.isPingModeEnabled;
        this.isDynamicModeEnabled = builder.isDynamicModeEnabled;
        this.dynamicReduction = builder.dynamicReduction;
        this.permissionMaxDistance = builder.permissionMaxDistance;
        this.clientPreferredDistance = builder.clientPreferredDistance;
        this.isBedrockPlayer = builder.isBedrockPlayer;
        this.isLuckPermsEvent = builder.isLuckPermsEvent;
        this.sendNoMessages = builder.sendNoMessages;
        this.isWorldChange = builder.isWorldChange;
        this.isSelfChange = builder.isSelfChange;
        this.isJoin = builder.isJoin;
    }
    
    /** @return player whose distance is being calculated */
    public Player getPlayer() { return player; }
    /** @return current PVDC activity state */
    public PlayerState getPlayerState() { return playerState; }
    /** @return configured default distance before saved preferences are applied */
    public int getBaseViewDistance() { return baseViewDistance; }
    /** @return saved player preference, or its configured sentinel */
    public int getSavedViewDistance() { return savedViewDistance; }
    /** @return administrator override, or its configured sentinel */
    public int getSavedOthersDistance() { return savedOthersDistance; }
    /** @return whether ping optimization is active */
    public boolean isPingModeEnabled() { return isPingModeEnabled; }
    /** @return whether dynamic optimization is active */
    public boolean isDynamicModeEnabled() { return isDynamicModeEnabled; }
    /** @return number of chunks removed by dynamic mode */
    public int getDynamicReduction() { return dynamicReduction; }
    /** @return permission-derived maximum distance */
    public int getPermissionMaxDistance() { return permissionMaxDistance; }
    /** @return client requested distance, or a nonpositive value if unknown */
    public int getClientPreferredDistance() { return clientPreferredDistance; }
    /** @return whether the player is connected through a Bedrock bridge */
    public boolean isBedrockPlayer() { return isBedrockPlayer; }
    /** @return whether this calculation is caused by a permission update */
    public boolean isLuckPermsEvent() { return isLuckPermsEvent; }
    /** @return whether user-facing messages should be suppressed */
    public boolean shouldSendNoMessages() { return sendNoMessages; }
    /** @return whether this calculation follows a world change */
    public boolean isWorldChange() { return isWorldChange; }
    /** @return whether this calculation was requested by the player for themselves */
    public boolean isSelfChange() { return isSelfChange; }
    /** @return whether this calculation happens during join */
    public boolean isJoin() { return isJoin; }

    /**
     * Gets the effective base distance considering saved values
     */
    public int getEffectiveBaseDistance() {
        if (savedOthersDistance != 0 && savedOthersDistance != -1) {
            return savedOthersDistance;
        }
        return savedViewDistance > 0 ? savedViewDistance : baseViewDistance;
    }
    
    public static class Builder {
        private final Player player;
        private PlayerState playerState = PlayerState.ACTIVE;
        private int baseViewDistance;
        private int savedViewDistance = -1;
        private int savedOthersDistance = 0;
        private boolean isPingModeEnabled = false;
        private boolean isDynamicModeEnabled = false;
        private int dynamicReduction = 0;
        private int permissionMaxDistance = 32;
        private int clientPreferredDistance = -1;
        private boolean isBedrockPlayer = false;
        private boolean isLuckPermsEvent = false;
        private boolean sendNoMessages = false;
        private boolean isWorldChange = false;
        private boolean isSelfChange = false;
        private boolean isJoin = false;

        /** Creates a builder for the player. Use {@link #builder(Player)} where possible. */
        public Builder(Player player) {
            this.player = player;
        }
        
        /** Sets the player's current activity state. */
        public Builder withPlayerState(PlayerState state) {
            this.playerState = state;
            return this;
        }
        
        /** Sets the configured base distance in chunks. */
        public Builder withBaseViewDistance(int distance) {
            this.baseViewDistance = distance;
            return this;
        }
        
        /** Sets the saved preference in chunks. */
        public Builder withSavedViewDistance(int distance) {
            this.savedViewDistance = distance;
            return this;
        }
        
        /** Sets the administrator override in chunks. */
        public Builder withSavedOthersDistance(int distance) {
            this.savedOthersDistance = distance;
            return this;
        }
        
        /** Sets whether ping optimization is active. */
        public Builder withPingMode(boolean enabled) {
            this.isPingModeEnabled = enabled;
            return this;
        }
        
        /** Sets dynamic mode state and its chunk reduction. */
        public Builder withDynamicMode(boolean enabled, int reduction) {
            this.isDynamicModeEnabled = enabled;
            this.dynamicReduction = reduction;
            return this;
        }
        
        /** Sets the permission-derived maximum distance in chunks. */
        public Builder withPermissionMaxDistance(int distance) {
            this.permissionMaxDistance = distance;
            return this;
        }
        
        /** Sets client preferred distance in chunks; use a nonpositive value if unknown. */
        public Builder withClientPreferredDistance(int distance) {
            this.clientPreferredDistance = distance;
            return this;
        }
        
        /** Marks whether the player is a Bedrock client. */
        public Builder withBedrockPlayer(boolean isBedrock) {
            this.isBedrockPlayer = isBedrock;
            return this;
        }
        
        /** Marks the calculation as a permission update. */
        public Builder withLuckPermsEvent(boolean isEvent) {
            this.isLuckPermsEvent = isEvent;
            return this;
        }
        
        /** Controls whether user-facing messages are suppressed. */
        public Builder withSendNoMessages(boolean noMessages) {
            this.sendNoMessages = noMessages;
            return this;
        }
        
        /** Marks the calculation as following a world change. */
        public Builder withWorldChange(boolean isWorldChange) {
            this.isWorldChange = isWorldChange;
            return this;
        }

        /** Marks the calculation as a self-service request. */
        public Builder withSelfChange(boolean isSelfChange) {
            this.isSelfChange = isSelfChange;
            return this;
        }

        /** Marks the calculation as occurring during join. */
        public Builder withJoin(boolean isJoin) {
            this.isJoin = isJoin;
            return this;
        }
        
        /** Builds an immutable calculation context. */
        public ViewDistanceCalculationContext build() {
            return new ViewDistanceCalculationContext(this);
        }
    }
    
    /**
     * Creates a builder for the context
     */
    public static Builder builder(Player player) {
        return new Builder(player);
    }
}
