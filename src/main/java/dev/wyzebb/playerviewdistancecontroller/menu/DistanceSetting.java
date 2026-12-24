package dev.wyzebb.playerviewdistancecontroller.menu;

import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.lang.MessageProcessor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;

/** A saved view distance that can be changed from the menus. */
enum DistanceSetting {
    PREFERENCE("menu-preference", Material.LIME_WOOL) {
        @Override
        int get(OfflinePlayer player, String world) {
            return Storage.getChunks(player, world);
        }

        @Override
        void set(OfflinePlayer player, String world, int distance) {
            Storage.setChunks(player, world, distance);
        }
    },
    ADMIN_OVERRIDE("menu-admin-override", Material.RED_WOOL) {
        @Override
        int get(OfflinePlayer player, String world) {
            return Storage.getAdminChunks(player, world);
        }

        @Override
        void set(OfflinePlayer player, String world, int distance) {
            Storage.setAdminChunks(player, world, distance);
        }
    };

    private final String textKey;
    private final Material material;

    DistanceSetting(String textKey, Material material) {
        this.textKey = textKey;
        this.material = material;
    }

    /** @return the saved distance, or 0 if unset */
    abstract int get(OfflinePlayer player, String world);

    /** Saves a distance, or clears it if it is 0. */
    abstract void set(OfflinePlayer player, String world, int distance);

    String getText() {
        return MessageProcessor.getText(textKey);
    }

    Material getMaterial() {
        return material;
    }
}
