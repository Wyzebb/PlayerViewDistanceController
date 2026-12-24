package dev.wyzebb.playerviewdistancecontroller.menu;

import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.List;

/** Lists worlds when each one has its own view distances. */
class WorldSelectionMenu extends PaginatedMenu<World> {
    private final Player target;
    private final DistanceSetting setting;

    WorldSelectionMenu(Player viewer, Player target, DistanceSetting setting) {
        super(viewer);
        this.target = target;
        this.setting = setting;
    }

    @Override
    protected String getTitle() {
        return MessageProcessor.getText("menu-title-worlds");
    }

    @Override
    protected int getTotalSlots() {
        return 36;
    }

    @Override
    protected List<World> getEntries() {
        return Bukkit.getWorlds();
    }

    @Override
    protected void addEntry(int slot, World world) {
        final String worldKey = world.getUID().toString();
        final Material material = switch (world.getEnvironment()) {
            case NETHER -> Material.NETHERRACK;
            case THE_END -> Material.END_STONE;
            default -> Material.GRASS_BLOCK;
        };

        setButton(slot, createItem(material, "§b" + world.getName(), getDistanceText(setting.get(target, worldKey)),
                        MessageProcessor.getText("menu-click-to-modify")),
                () -> TargetMenu.runIfOnline(viewer, target,
                        () -> new NumberSelectionMenu(viewer, target, setting, worldKey).open()));
    }

    @Override
    protected Runnable getBackAction() {
        return () -> new ActionSelectionMenu(viewer, target).open();
    }
}
