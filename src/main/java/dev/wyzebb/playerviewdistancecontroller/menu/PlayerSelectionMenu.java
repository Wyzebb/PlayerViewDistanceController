package dev.wyzebb.playerviewdistancecontroller.menu;

import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Lists online players to choose who to manage. */
public class PlayerSelectionMenu extends PaginatedMenu<Player> {
    public PlayerSelectionMenu(Player viewer) {
        super(viewer);
    }

    @Override
    protected String getTitle() {
        return MessageProcessor.getText("menu-title-players");
    }

    @Override
    protected int getTotalSlots() {
        return 54;
    }

    @Override
    protected List<Player> getEntries() {
        final List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        players.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        return players;
    }

    @Override
    protected void addEntry(int slot, Player player) {
        final ItemStack head = createItem(Material.PLAYER_HEAD, "§b" + player.getName(), MessageProcessor.getText("menu-click-to-modify"));
        final SkullMeta meta = (SkullMeta) head.getItemMeta();
        meta.setPlayerProfile(player.getPlayerProfile());
        head.setItemMeta(meta);

        setButton(slot, head, () -> new ActionSelectionMenu(viewer, player).open());
    }

    @Override
    protected Runnable getBackAction() {
        return null;
    }
}
