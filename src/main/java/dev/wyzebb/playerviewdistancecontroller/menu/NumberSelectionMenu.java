package dev.wyzebb.playerviewdistancecontroller.menu;

import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.data.ViewDistanceContextFactory;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import dev.wyzebb.playerviewdistancecontroller.utility.ClampAmountUtility;
import dev.wyzebb.playerviewdistancecontroller.utility.ViewDistanceUtility;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Changes one of a player's saved view distances. */
class NumberSelectionMenu extends TargetMenu {
    private final DistanceSetting setting;
    private final String world;
    private int distance;

    NumberSelectionMenu(Player viewer, Player target, DistanceSetting setting, String world) {
        super(viewer, target);
        this.setting = setting;
        this.world = world;

        final int saved = setting.get(target, world);
        this.distance = ClampAmountUtility.clampChunkValue(saved > 0 ? saved : ViewDistanceContextFactory.getPreferredDistance(target));
    }

    @Override
    protected String getTitle() {
        return MessageProcessor.getText("menu-title-number");
    }

    @Override
    protected int getTotalSlots() {
        return 18;
    }

    @Override
    protected void addButtons() {
        addChangeButton(0, -5);
        addChangeButton(1, -3);
        addChangeButton(2, -1);
        addChangeButton(6, 1);
        addChangeButton(7, 3);
        addChangeButton(8, 5);

        final ItemStack current = createItem(setting.getMaterial(), setting.getText(), getDistanceText(distance));
        current.setAmount(distance);
        setButton(4, current, null);

        setButton(9, createItem(Material.DARK_OAK_DOOR, MessageProcessor.getText("menu-back")), this::goBack);
        setTargetButton(13, createItem(Material.LIME_CONCRETE, MessageProcessor.getText("menu-confirm"), getDistanceText(distance)),
                () -> save(distance));
        if (setting.get(target, world) > 0) {
            setTargetButton(17, createItem(Material.BARRIER, MessageProcessor.getText("menu-clear")), () -> save(0));
        }
    }

    private void addChangeButton(int slot, int change) {
        final String name = change > 0 ? "§a+" + change : "§c" + change;
        setButton(slot, createItem(change > 0 ? Material.GREEN_WOOL : Material.RED_WOOL, name), () -> {
            distance = ClampAmountUtility.clampChunkValue(distance + change);
            refresh();
        });
    }

    private void save(int newDistance) {
        setting.set(target, world, newDistance);

        plugin.runForPlayer(target, () -> {
            // Another world's distance only applies once the player goes there
            if (!world.equals(Storage.getWorldKey(target))) return;

            ViewDistanceUtility.recalculate(target);
            MessageProcessor.processMessage("target-view-distance-change", MessageType.SUCCESS, target,
                    "chunks", ViewDistanceContextFactory.getPreferredDistance(target));
        });
        if (newDistance > 0 && !viewer.equals(target)) {
            MessageProcessor.processMessage("sender-view-distance-change", MessageType.SUCCESS, viewer,
                    "chunks", newDistance, "target-player", target.getName());
        }
        goBack();
    }

    private void goBack() {
        if (world.equals(Storage.DEFAULT_WORLD)) {
            new ActionSelectionMenu(viewer, target).open();
        } else {
            new WorldSelectionMenu(viewer, target, setting).open();
        }
    }
}
