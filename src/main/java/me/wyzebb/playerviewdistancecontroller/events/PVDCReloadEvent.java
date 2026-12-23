package me.wyzebb.playerviewdistancecontroller.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired after PVDC successfully reloads its configuration and refreshes modes. */
public class PVDCReloadEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    /** Returns the getHandlerList value.
     * @return the result of this operation
     */
    public static HandlerList getHandlerList() { return HANDLERS; }
}
