package dev.wyzebb.playerviewdistancecontroller.data;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Logger;

/** Imports the per-player YAML files used by PVDC 2.x. Players who already have data in the database keep it. */
public final class LegacyDataImporter {
    private final File folder;
    private final File importedFolder;
    private final Logger logger;

    public LegacyDataImporter(File dataFolder, Logger logger) {
        this.folder = new File(dataFolder, "players");
        this.importedFolder = new File(dataFolder, "players-imported");
        this.logger = logger;
    }

    public boolean hasData() {
        return folder.isDirectory();
    }

    /**
     * Imports every file in one transaction, then renames the folder so that it only happens once.
     *
     * @param insertIgnore the database's statement for inserting a row unless it exists
     */
    public void importInto(Connection connection, String insertIgnore) throws SQLException {
        final File[] files = folder.listFiles((directory, name) -> name.endsWith(".yml"));
        if (files == null) return;

        int imported = 0;
        connection.setAutoCommit(false);
        try (PreparedStatement user = connection.prepareStatement(
                insertIgnore + " INTO users (player_uuid, ping_mode) VALUES (?, ?)");
             PreparedStatement distances = connection.prepareStatement(
                     insertIgnore + " INTO vd_data (player_uuid, world, vd, vd_admin) VALUES (?, ?, ?, ?)")) {
            for (final File file : files) {
                final String playerId = file.getName().substring(0, file.getName().length() - ".yml".length());
                if (!isUuid(playerId)) {
                    logger.warning("Skipped players/" + file.getName() + " because its name is not a player's UUID");
                    continue;
                }

                final YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
                user.setString(1, playerId);
                user.setBoolean(2, data.getBoolean("pingMode"));
                user.executeUpdate();

                distances.setString(1, playerId);
                distances.setString(2, Storage.DEFAULT_WORLD);
                distances.setInt(3, Math.max(0, data.getInt("chunks")));
                distances.setInt(4, Math.max(0, data.getInt("chunksOthers")));
                distances.executeUpdate();
                imported++;
            }
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }

        logger.info("Imported saved data for " + imported + " players from 2.x");
        if (!folder.renameTo(importedFolder)) {
            logger.warning("Could not rename the players folder to " + importedFolder.getName()
                    + ". Please move or delete it to stop it from being imported again");
        }
    }

    private static boolean isUuid(String text) {
        try {
            UUID.fromString(text);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
