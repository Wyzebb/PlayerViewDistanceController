package me.wyzebb.playerviewdistancecontroller.menu;

import me.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import me.wyzebb.playerviewdistancecontroller.lang.MessageType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** A menu for managing one player. */
abstract class TargetMenu extends Menu {
    protected final Player target;

    protected TargetMenu(Player viewer, Player target) {
        super(viewer);
        this.target = target;
    }

    /** Adds a button that only works while the target is online. */
    protected void setTargetButton(int slot, ItemStack item, Runnable action) {
        setButton(slot, item, () -> runIfOnline(viewer, target, action));
    }

    /** Runs an action, or returns to the player list if the target has left. */
    static void runIfOnline(Player viewer, Player target, Runnable action) {
        if (target.isOnline()) {
            action.run();
            return;
        }
        MessageProcessor.processMessage("player-not-found", MessageType.ERROR, viewer, "target-player", target.getName());
        new PlayerSelectionMenu(viewer).open();
    }
}
