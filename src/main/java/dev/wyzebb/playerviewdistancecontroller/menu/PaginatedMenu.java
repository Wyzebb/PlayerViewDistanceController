package dev.wyzebb.playerviewdistancecontroller.menu;

import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/** A menu showing a list, with page controls in the bottom row. */
abstract class PaginatedMenu<T> extends Menu {
    private static final int ROW = 9;

    private int page = 0;

    protected PaginatedMenu(Player viewer) {
        super(viewer);
    }

    protected abstract List<T> getEntries();
    protected abstract void addEntry(int slot, T entry);

    /** Goes to the previous menu, or null if this is the first. */
    protected abstract Runnable getBackAction();

    @Override
    protected void addButtons() {
        final List<T> entries = getEntries();
        final int pageSize = getTotalSlots() - ROW;
        final int lastPage = Math.max(0, (entries.size() - 1) / pageSize);
        page = Math.min(page, lastPage);

        final int start = page * pageSize;
        for (int i = start; i < Math.min(entries.size(), start + pageSize); i++) {
            addEntry(i - start, entries.get(i));
        }

        if (page > 0) addControl(2, Material.ARROW, "menu-previous-page", () -> changePage(-1));
        if (page < lastPage) addControl(6, Material.ARROW, "menu-next-page", () -> changePage(1));

        final Runnable back = getBackAction();
        if (back != null) {
            addControl(4, Material.DARK_OAK_DOOR, "menu-back", back);
        } else {
            addControl(4, Material.BARRIER, "menu-close", viewer::closeInventory);
        }
    }

    private void addControl(int column, Material material, String textKey, Runnable action) {
        setButton(getTotalSlots() - ROW + column, createItem(material, MessageProcessor.getText(textKey)), action);
    }

    private void changePage(int change) {
        page += change;
        refresh();
    }
}
