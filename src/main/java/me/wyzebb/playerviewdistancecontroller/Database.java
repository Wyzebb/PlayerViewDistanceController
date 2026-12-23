package me.wyzebb.playerviewdistancecontroller;

import me.wyzebb.playerviewdistancecontroller.data.Storage;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public final class Database {
    private static final Database INSTANCE = new Database();
    private Connection connection;
    private StorageType currentType;
    private ExecutorService writeQueue;

    /** Returns the createUser value.
     * @param player parameter used by this operation
     * @return the result of this operation
     */
    public boolean createUser(Player player) {
        synchronized (Storage.class) {
            try {
                String sql;
                if (currentType == StorageType.MYSQL) {
                    sql = "INSERT IGNORE INTO users (player_uuid) VALUES (?)";
                } else {
                    sql = "INSERT OR IGNORE INTO users (player_uuid) VALUES (?)";
                }

                final PreparedStatement statement = connection.prepareStatement(sql);
                statement.setString(1, player.getUniqueId().toString());

                statement.executeUpdate();
                statement.close();

                // The user may already exist. INSERT IGNORE / INSERT OR IGNORE still
                // means the database is ready to load and apply that user's settings.
                return true;
            } catch (Exception e) {
                e.printStackTrace();
                return false;
            }
        }
    }

    /** Performs the updateVdRowInt operation.
     * @param field parameter used by this operation
     * @param player parameter used by this operation
     * @param world parameter used by this operation
     * @param value parameter used by this operation
     */
    public void updateVdRowInt(String field, OfflinePlayer player, String world, int value) {
        if (!field.equals("vd") && !field.equals("vd_admin")) throw new IllegalArgumentException("Unsupported data column: " + field);
        synchronized (Storage.class) {
            try {
                String sql;
                if (currentType == StorageType.MYSQL) {
                    sql = "INSERT INTO vd_data (player_uuid, world, " + field + ") " +
                          "VALUES (?, ?, ?) " +
                          "ON DUPLICATE KEY UPDATE " +
                          field + " = VALUES(" + field + "), updated_at = CURRENT_TIMESTAMP";
                } else {
                    sql = "INSERT INTO vd_data (player_uuid, world, " + field + ") " +
                          "VALUES (?, ?, ?) " +
                          "ON CONFLICT(player_uuid, world) DO UPDATE SET " +
                          field + " = excluded." + field + ", updated_at = CURRENT_TIMESTAMP";
                }

                final PreparedStatement statement = connection.prepareStatement(sql);
                statement.setString(1, player.getUniqueId().toString());
                statement.setString(2, plugin.getPluginConfig().isWorldIndependent() && world != null && !world.isBlank() ? world : "DEFAULT");
                statement.setInt(3, value);

                statement.executeUpdate();
                statement.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /** Performs the updateUserBoolean operation.
     * @param field parameter used by this operation
     * @param player parameter used by this operation
     * @param value parameter used by this operation
     */
    public void updateUserBoolean(String field, OfflinePlayer player, boolean value) {
        if (!field.equals("ping_mode")) throw new IllegalArgumentException("Unsupported user column: " + field);
        synchronized (Storage.class) {
            try {
                String sql;
                if (currentType == StorageType.MYSQL) {
                    sql = "INSERT INTO users (player_uuid, " + field + ") " +
                          "VALUES (?, ?) " +
                          "ON DUPLICATE KEY UPDATE " +
                          field + " = VALUES(" + field + "), updated_at = CURRENT_TIMESTAMP";
                } else {
                    sql = "INSERT INTO users (player_uuid, " + field + ") " +
                          "VALUES (?, ?) " +
                          "ON CONFLICT(player_uuid) DO UPDATE SET " +
                          field + " = excluded." + field + ", updated_at = CURRENT_TIMESTAMP";
                }

                final PreparedStatement statement = connection.prepareStatement(sql);
                statement.setString(1, player.getUniqueId().toString());
                statement.setBoolean(2, value);

                statement.executeUpdate();
                statement.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /** Performs the load operation.
     */
    public void load() {
        if (writeQueue == null || writeQueue.isShutdown()) {
            writeQueue = Executors.newSingleThreadExecutor(runnable -> {
                Thread thread = new Thread(runnable, "PVDC-Database-Writer");
                thread.setDaemon(true);
                return thread;
            });
        }
        this.connect();
        this.createTables();
    }

    /** Queues database writes in order so async calls cannot race or reuse the connection concurrently. */
    public synchronized void enqueueWrite(Runnable write) {
        if (writeQueue == null || writeQueue.isShutdown()) throw new IllegalStateException("Database writer is not running");
        writeQueue.execute(write);
    }

    private void connect() {
        try {
            if (this.connection != null && !this.connection.isClosed()) {
                return;
            }

            if (plugin.getPluginConfig().getDatabaseType() == StorageType.MYSQL) {
                currentType = StorageType.MYSQL;
                Class.forName("com.mysql.cj.jdbc.Driver");

                final String jdbcUrl = "jdbc:mysql://" + plugin.getPluginConfig().getDatabaseHost() + ":" + plugin.getPluginConfig().getDatabasePort() + "/" + plugin.getPluginConfig().getDatabaseDatabase() + "?useSSL=false&autoReconnect=true";

                plugin.getLogger().info("Connecting to MySQL database: " + jdbcUrl + " with user " + plugin.getPluginConfig().getDatabaseUsername());

                connection = DriverManager.getConnection(jdbcUrl, plugin.getPluginConfig().getDatabaseUsername(), plugin.getPluginConfig().getDatabasePassword());

                plugin.getLogger().info("Successfully connected to MySQL database");
            } else {
                currentType = StorageType.SQLITE;
                Class.forName("org.sqlite.JDBC");

                File sqliteFile = new File(plugin.getPluginConfig().getSqlitePath());
                File parent = sqliteFile.getAbsoluteFile().getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    throw new IllegalStateException("Could not create SQLite directory: " + parent);
                }
                final String jdbcUrl = "jdbc:sqlite:" + sqliteFile.getPath();

                connection = DriverManager.getConnection(jdbcUrl);

                // Enable foreign keys for SQLite (disabled by default)
                try (Statement stmt = connection.createStatement()) {
                    stmt.execute("PRAGMA foreign_keys = ON");
                    stmt.execute("PRAGMA busy_timeout = 5000");
                }

                plugin.getLogger().info("Successfully connected to SQLite database");
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to connect to database: " + e.getMessage());
            throw new IllegalStateException("Could not connect to configured database", e);
        }
    }

    private void createTables() {
        try {
            final Statement statement = connection.createStatement();

            // Create users table
            statement.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "player_uuid VARCHAR(36) NOT NULL PRIMARY KEY," +
                    "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                    "updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                    "ping_mode BOOLEAN NOT NULL DEFAULT FALSE" +
                    ")" + (currentType == StorageType.MYSQL ? " ENGINE=InnoDB" : ""));

            // Create vd_data table
            statement.execute("CREATE TABLE IF NOT EXISTS vd_data (" +
                    "player_uuid VARCHAR(36) NOT NULL," +
                    "world VARCHAR(36) NOT NULL," +
                    "vd INTEGER NOT NULL DEFAULT 0," +
                    "vd_admin INTEGER NOT NULL DEFAULT 0," +
                    "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                    "updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                    "PRIMARY KEY (player_uuid, world)," +
                    "FOREIGN KEY (player_uuid) REFERENCES users(player_uuid) ON DELETE CASCADE" +
                    ")" + (currentType == StorageType.MYSQL ? " ENGINE=InnoDB" : ""));

            // For SQLite, create triggers to auto-update the updated_at field
            if (currentType == StorageType.SQLITE) {
                // Trigger for users table
                statement.execute("CREATE TRIGGER IF NOT EXISTS users_updated_at " +
                        "AFTER UPDATE ON users " +
                        "BEGIN " +
                        "UPDATE users SET updated_at = CURRENT_TIMESTAMP WHERE player_uuid = NEW.player_uuid; " +
                        "END");

                // Trigger for vd_data table
                statement.execute("CREATE TRIGGER IF NOT EXISTS vd_data_updated_at " +
                        "AFTER UPDATE ON vd_data " +
                        "BEGIN " +
                        "UPDATE vd_data SET updated_at = CURRENT_TIMESTAMP WHERE player_uuid = NEW.player_uuid AND world = NEW.world; " +
                        "END");
            }

            statement.close();

        } catch (Exception e) {
            plugin.getLogger().severe("Failed to create database tables: " + e.getMessage());
            throw new IllegalStateException("Could not create configured database tables", e);
        }
    }

    /** Performs the close operation.
     */
    public void close() {
        try {
            if (writeQueue != null) {
                writeQueue.shutdown();
                if (!writeQueue.awaitTermination(10, TimeUnit.SECONDS)) writeQueue.shutdownNow();
            }
            synchronized (Storage.class) {
            if (connection != null && !connection.isClosed()) {
                connection.close();

                plugin.getLogger().info("Disconnected from the database");
            }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public enum StorageType {
        MYSQL,
        SQLITE
    }

    /** Returns the getInstance value.
     * @return the result of this operation
     */
    public static Database getInstance() {
        return INSTANCE;
    }

    /** Returns the getConnection value.
     * @return the result of this operation
     */
    public static Connection getConnection() {
        return INSTANCE.connection;
    }
}
