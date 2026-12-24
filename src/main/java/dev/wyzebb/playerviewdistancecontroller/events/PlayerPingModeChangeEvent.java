package dev.wyzebb.playerviewdistancecontroller.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired when PVDC changes whether ping optimization is enabled for a player. */
public class PlayerPingModeChangeEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final boolean enabled;
    /** Creates an event for a player turning ping mode on or off. */
    public PlayerPingModeChangeEvent(Player player, boolean enabled) { this.player = player; this.enabled = enabled; }
    /** @return the affected player */ public Player getPlayer() { return player; }
    /** @return true when ping optimization is enabled */ public boolean isEnabled() { return enabled; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
