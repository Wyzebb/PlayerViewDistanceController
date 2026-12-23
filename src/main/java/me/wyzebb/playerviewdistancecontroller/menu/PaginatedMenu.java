package me.wyzebb.playerviewdistancecontroller.menu;

import org.bukkit.ChatColor;
import org.bukkit.Material;

public abstract class PaginatedMenu extends Menu {
    protected int maxItemsPerPage = 45;
    protected int page = 0;
    protected int slotI = 0;
    public PaginatedMenu(PlayerMenuHandler playerMenuHandler) {
        super(playerMenuHandler);
    }

    protected void showPage(int requestedPage, int itemCount) {
        int pages = Math.max(1, (itemCount + maxItemsPerPage - 1) / maxItemsPerPage);
        page = Math.max(0, Math.min(requestedPage, pages - 1));
        open();
    }
    public void addPageControls(){
        int lastRow = inventory.getSize() - 9;
        inventory.setItem(lastRow + 2, makeItem(Material.DARK_OAK_BUTTON, ChatColor.GREEN + "Back", ""));
        inventory.setItem(lastRow + 4, makeItem(Material.BARRIER, ChatColor.RED + "Close", ""));
        inventory.setItem(lastRow + 6, makeItem(Material.DARK_OAK_BUTTON, ChatColor.GREEN + "Next", ""));
    }
    public int getMaxItemsPerPage() {
        return maxItemsPerPage;
    }
}
