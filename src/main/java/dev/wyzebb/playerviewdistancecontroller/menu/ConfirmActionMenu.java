package dev.wyzebb.playerviewdistancecontroller.menu;

import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Asks the viewer to confirm an action on a player. */
class ConfirmActionMenu extends TargetMenu {
    private final String actionText;
    private final Runnable onConfirm;

    ConfirmActionMenu(Player viewer, Player target, String actionText, Runnable onConfirm) {
        super(viewer, target);
        this.actionText = actionText;
        this.onConfirm = onConfirm;
    }

    @Override
    protected String getTitle() {
        return MessageProcessor.getText("menu-title-confirm");
    }

    @Override
    protected int getTotalSlots() {
        return 9;
    }

    @Override
    protected void addButtons() {
        setTargetButton(3, createItem(Material.LIME_CONCRETE, MessageProcessor.getText("menu-confirm"), actionText, "§7" + target.getName()), onConfirm);
        setButton(5, createItem(Material.BARRIER, MessageProcessor.getText("menu-cancel")),
                () -> new ActionSelectionMenu(viewer, target).open());
    }
}
