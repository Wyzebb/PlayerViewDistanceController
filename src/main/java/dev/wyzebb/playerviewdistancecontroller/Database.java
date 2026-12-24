package dev.wyzebb.playerviewdistancecontroller;

import dev.wyzebb.playerviewdistancecontroller.config.PluginConfig;
import dev.wyzebb.playerviewdistancecontroller.data.LegacyDataImporter;
import dev.wyzebb.playerviewdistancecontroller.data.PlayerData;
import dev.wyzebb.playerviewdistancecontroller.data.Storage;
import dev.wyzebb.playerviewdistancecontroller.models.WorldDataRow;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/**
 * Owns the database connection. Everything runs in order on one thread, so a read always sees earlier writes.
 */
public final class Database {
    private static final Database INSTANCE = new Database();
    private static final int TIMEOUT_SECONDS = 10;

    /** Work that uses the connection. */
    @FunctionalInterface
    private interface Query<T> {
        T run(Connection connection) throws SQLException;
    }

    private ExecutorService executor;
    private volatile Connection connection;
    private StorageType type;
    private volatile boolean saving;

    private Database() {
    }

    public static Database getInstance() {
        return INSTANCE;
    }

    public enum StorageType {
        MYSQL,
        SQLITE
    }

    /** Connects, creates missing tables and imports any data from 2.x. */
    public void load() throws SQLException {
        // Decided once, so that turning saving on in a reload can't overwrite saved data with data from this session
        saving = plugin.getPluginConfig().savePlayerData();
        if (!saving) return;

        type = plugin.getPluginConfig().getDatabaseType();
        executor = Executors.newSingleThreadExecutor(runnable -> {
            final Thread thread = new Thread(runnable, "PVDC Database");
            thread.setDaemon(true);
            return thread;
        });

        query(database -> {
            createTables(database);
            return null;
        });
        plugin.getLogger().info("Connected to the " + (type == StorageType.MYSQL ? "MySQL" : "SQLite") + " database");

        final LegacyDataImporter importer = new LegacyDataImporter(plugin.getDataFolder(), plugin.getLogger());
        if (importer.hasData()) {
            // Wait however long this takes, so that nobody can join before their data is there
            plugin.getLogger().info("Importing saved data from 2.x. This only happens once...");
            try {
                importer.importInto(connection, insertIgnore());
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not import data from 2.x. It will be tried again on the next start", e);
            }
        }
    }

    /** @return whether player data is saved, rather than only kept while players are online */
    public boolean isSaving() {
        return saving;
    }

    /** Finishes saving and disconnects. */
    public void close() {
        if (executor == null) return;

        executor.shutdown();
        try {
            if (!executor.awaitTermination(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                plugin.getLogger().severe("The database took too long to respond, so some changes may not be saved!");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        try {
            if (connection != null) connection.close();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Could not close the database", e);
        }
        connection = null;
        executor = null;
    }

    /** Makes sure a player exists in the users table. */
    public void createUser(UUID playerId) {
        execute("save player " + playerId, database -> {
            insertUser(database, playerId);
            return null;
        });
    }

    public void saveDistances(UUID playerId, String world, PlayerData.Distances distances) {
        final String sql = "INSERT INTO vd_data (player_uuid, world, vd, vd_admin) VALUES (?, ?, ?, ?) "
                + onConflict("player_uuid, world", "vd", "vd_admin");

        execute("save the view distance of " + playerId, database -> {
            insertUser(database, playerId);
            try (PreparedStatement statement = database.prepareStatement(sql)) {
                statement.setString(1, playerId.toString());
                statement.setString(2, world);
                statement.setInt(3, distances.chunks());
                statement.setInt(4, distances.adminChunks());
                statement.executeUpdate();
            }
            return null;
        });
    }

    public void savePingMode(UUID playerId, boolean pingMode) {
        final String sql = "INSERT INTO users (player_uuid, ping_mode) VALUES (?, ?) "
                + onConflict("player_uuid", "ping_mode");

        execute("save the ping mode of " + playerId, database -> {
            try (PreparedStatement statement = database.prepareStatement(sql)) {
                statement.setString(1, playerId.toString());
                statement.setBoolean(2, pingMode);
                statement.executeUpdate();
            }
            return null;
        });
    }

    /** Loads everything saved for a player, waiting for the database. */
    public PlayerData loadPlayer(UUID playerId) throws SQLException {
        return query(database -> Storage.createData(readPingMode(database, playerId), readRows(database, playerId)));
    }

    /** Loads the rows saved for a player, waiting for the database. */
    public List<WorldDataRow> loadRows(UUID playerId) throws SQLException {
        return query(database -> readRows(database, playerId));
    }

    /** Checks whether a player has ever been saved, waiting for the database. */
    public boolean userExists(UUID playerId) throws SQLException {
        return query(database -> {
            try (PreparedStatement statement = database.prepareStatement("SELECT 1 FROM users WHERE player_uuid = ?")) {
                statement.setString(1, playerId.toString());
                try (ResultSet result = statement.executeQuery()) {
                    return result.next();
                }
            }
        });
    }

    private static boolean readPingMode(Connection database, UUID playerId) throws SQLException {
        try (PreparedStatement statement = database.prepareStatement("SELECT ping_mode FROM users WHERE player_uuid = ?")) {
            statement.setString(1, playerId.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getBoolean("ping_mode");
            }
        }
    }

    private static List<WorldDataRow> readRows(Connection database, UUID playerId) throws SQLException {
        final List<WorldDataRow> rows = new ArrayList<>();
        try (PreparedStatement statement = database.prepareStatement("SELECT * FROM vd_data WHERE player_uuid = ?")) {
            statement.setString(1, playerId.toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(new WorldDataRow(
                            result.getString("world"),
                            result.getInt("vd"),
                            result.getInt("vd_admin"),
                            result.getString("created_at"),
                            result.getString("updated_at")
                    ));
                }
            }
        }
        return rows;
    }

    private void insertUser(Connection database, UUID playerId) throws SQLException {
        try (PreparedStatement statement = database.prepareStatement(insertIgnore() + " INTO users (player_uuid) VALUES (?)")) {
            statement.setString(1, playerId.toString());
            statement.executeUpdate();
        }
    }

    private String insertIgnore() {
        return type == StorageType.MYSQL ? "INSERT IGNORE" : "INSERT OR IGNORE";
    }

    private String onConflict(String key, String... columns) {
        final StringBuilder sql = new StringBuilder(type == StorageType.MYSQL
                ? "ON DUPLICATE KEY UPDATE "
                : "ON CONFLICT(" + key + ") DO UPDATE SET ");
        for (final String column : columns) {
            sql.append(column).append(" = ")
                    .append(type == StorageType.MYSQL ? "VALUES(" + column + ")" : "excluded." + column)
                    .append(", ");
        }
        return sql.append("updated_at = CURRENT_TIMESTAMP").toString();
    }

    private void createTables(Connection database) throws SQLException {
        final String engine = type == StorageType.MYSQL ? " ENGINE=InnoDB" : "";

        try (Statement statement = database.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS users ("
                    + "player_uuid VARCHAR(36) NOT NULL PRIMARY KEY,"
                    + "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "ping_mode BOOLEAN NOT NULL DEFAULT FALSE"
                    + ")" + engine);

            statement.execute("CREATE TABLE IF NOT EXISTS vd_data ("
                    + "player_uuid VARCHAR(36) NOT NULL,"
                    + "world VARCHAR(36) NOT NULL,"
                    + "vd INTEGER NOT NULL DEFAULT 0,"
                    + "vd_admin INTEGER NOT NULL DEFAULT 0,"
                    + "created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                    + "PRIMARY KEY (player_uuid, world),"
                    + "FOREIGN KEY (player_uuid) REFERENCES users(player_uuid) ON DELETE CASCADE"
                    + ")" + engine);
        }
    }

    /** Gets the connection, reconnecting if it was lost. MySQL closes connections that aren't used for a while. */
    private Connection connect() throws SQLException {
        if (connection != null) {
            if (type == StorageType.SQLITE || connection.isValid(2)) return connection;
            try {
                connection.close();
            } catch (SQLException ignored) {
                // Already lost
            }
            connection = null;
        }

        final PluginConfig config = plugin.getPluginConfig();
        try {
            Class.forName(type == StorageType.MYSQL ? "com.mysql.cj.jdbc.Driver" : "org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("The database driver is missing", e);
        }

        if (type == StorageType.MYSQL) {
            final String url = "jdbc:mysql://" + config.getDatabaseHost() + ":" + config.getDatabasePort() + "/" + config.getDatabaseName();
            final Properties properties = new Properties();
            properties.setProperty("user", config.getDatabaseUsername());
            properties.setProperty("password", config.getDatabasePassword());
            // Use encryption when the server supports it. Servers without it need the public key for MySQL 8 logins
            properties.setProperty("sslMode", "PREFERRED");
            properties.setProperty("allowPublicKeyRetrieval", "true");
            properties.setProperty("connectTimeout", "5000");
            properties.setProperty("socketTimeout", "10000");
            connection = DriverManager.getConnection(url, properties);
        } else {
            final File file = config.getSqliteFile().getAbsoluteFile();
            if (!file.getParentFile().isDirectory() && !file.getParentFile().mkdirs()) {
                throw new SQLException("Could not create the folder " + file.getParent());
            }
            connection = DriverManager.getConnection("jdbc:sqlite:" + file.getPath());
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
                statement.execute("PRAGMA busy_timeout = 5000");
            }
        }
        return connection;
    }

    /** Runs a query and waits for its result. */
    private <T> T query(Query<T> query) throws SQLException {
        if (executor == null) throw new SQLException("The database is not connected");
        try {
            return executor.submit(() -> query.run(connect())).get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof SQLException cause ? cause : new SQLException(e.getCause());
        } catch (TimeoutException | RejectedExecutionException e) {
            throw new SQLException("The database did not respond", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Interrupted while waiting for the database", e);
        }
    }

    /** Runs a query in the background, logging any failure. */
    private void execute(String description, Query<Void> query) {
        if (executor == null) return;
        executor.execute(() -> {
            try {
                query.run(connect());
            } catch (Exception e) {
                plugin.getLogger().log(Level.SEVERE, "Could not " + description, e);
            }
        });
    }
}
