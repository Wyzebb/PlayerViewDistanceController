package dev.wyzebb.playerviewdistancecontroller.menu;

import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageType;
import dev.wyzebb.playerviewdistancecontroller.utility.PlayerDataManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Shows the settings that can be changed for one player. */
class ActionSelectionMenu extends TargetMenu {
    ActionSelectionMenu(Player viewer, Player target) {
        super(viewer, target);
    }

    @Override
    protected String getTitle() {
        return MessageProcessor.getText("menu-title-actions", "target-player", target.getName());
    }

    @Override
    protected int getTotalSlots() {
        return 27;
    }

    @Override
    protected void addButtons() {
        addDistanceButton(10, DistanceSetting.PREFERENCE);
        addDistanceButton(12, DistanceSetting.ADMIN_OVERRIDE);

        if (plugin.isPingModeAvailable() && viewer.hasPermission("pvdc.ping-mode-set-others")) {
            final boolean pingMode = Storage.isPingMode(target);
            setTargetButton(14, createItem(pingMode ? Material.LIME_DYE : Material.GRAY_DYE,
                    MessageProcessor.getText("menu-ping-mode", "mode", MessageProcessor.getModeText(pingMode)),
                    MessageProcessor.getText("menu-click-to-modify")), () -> {
                PlayerDataManager.setPingMode(target, !pingMode);
                refresh();
            });
        }

        if (viewer.hasPermission("pvdc.reset-others")) {
            final String text = MessageProcessor.getText("menu-reset");
            setTargetButton(16, createItem(Material.TNT, text),
                    () -> new ConfirmActionMenu(viewer, target, text, this::reset).open());
        }

        setButton(22, createItem(Material.DARK_OAK_DOOR, MessageProcessor.getText("menu-back")),
                () -> new PlayerSelectionMenu(viewer).open());
    }

    private void addDistanceButton(int slot, DistanceSetting setting) {
        final boolean worldIndependent = plugin.getPluginConfig().isWorldIndependent();
        final String modify = MessageProcessor.getText("menu-click-to-modify");

        // With separate worlds there isn't a single value to show, so the next menu lists them
        setTargetButton(slot, worldIndependent
                ? createItem(setting.getMaterial(), setting.getText(), modify)
                : createItem(setting.getMaterial(), setting.getText(),
                        getDistanceText(setting.get(target, Storage.DEFAULT_WORLD)), modify), () -> {
            if (worldIndependent) {
                new WorldSelectionMenu(viewer, target, setting).open();
            } else {
                new NumberSelectionMenu(viewer, target, setting, Storage.DEFAULT_WORLD).open();
            }
        });
    }

    private void reset() {
        PlayerDataManager.resetPlayerData(target);
        MessageProcessor.processMessage("reset", MessageType.SUCCESS, viewer, "target-player", target.getName());
        open();
    }
}
