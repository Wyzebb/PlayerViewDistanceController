package dev.wyzebb.playerviewdistancecontroller.events;

import org.bukkit.OfflinePlayer;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired after a player's saved view distances and ping mode are reset. */
public class PlayerPreferenceResetEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final OfflinePlayer player;
    /** Creates an event for a player's preference reset. */
    public PlayerPreferenceResetEvent(OfflinePlayer player) { this.player = player; }
    /** @return player whose saved data was reset, who may be offline */
    public OfflinePlayer getPlayer() { return player; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
