package me.wyzebb.playerviewdistancecontroller.events;

import org.bukkit.OfflinePlayer;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired when PVDC clears a player's saved view-distance preferences. */
public class PlayerPreferenceResetEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final OfflinePlayer player;
    /** Creates an event for a player's preference reset. */
    public PlayerPreferenceResetEvent(OfflinePlayer player) { this.player = player; }
    /** @return player whose saved preferences were cleared */
    public OfflinePlayer getPlayer() { return player; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    /** Returns the getHandlerList value.
     * @return the result of this operation
     */
    public static HandlerList getHandlerList() { return HANDLERS; }
}
