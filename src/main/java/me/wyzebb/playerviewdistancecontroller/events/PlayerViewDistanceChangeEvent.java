package me.wyzebb.playerviewdistancecontroller.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired after PVDC successfully applies a player's calculated view distance. */
public class PlayerViewDistanceChangeEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final int previousDistance;
    private final int newDistance;
    /** Creates an event describing an applied view distance change. */
    public PlayerViewDistanceChangeEvent(Player player, int previousDistance, int newDistance) {
        this.player = player; this.previousDistance = previousDistance; this.newDistance = newDistance;
    }
    /** @return the affected player */
    public Player getPlayer() { return player; }
    /** @return view distance before the update, in chunks */
    public int getPreviousDistance() { return previousDistance; }
    /** @return view distance after the update, in chunks */
    public int getNewDistance() { return newDistance; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    /** Returns the getHandlerList value.
     * @return the result of this operation
     */
    public static HandlerList getHandlerList() { return HANDLERS; }
}
