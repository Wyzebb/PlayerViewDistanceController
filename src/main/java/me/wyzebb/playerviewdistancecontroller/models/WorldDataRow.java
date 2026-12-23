package me.wyzebb.playerviewdistancecontroller.models;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.UUID;

public final class WorldDataRow {
    private final UUID playerUUID;
    private final String world;
    private final int vd;
    private final int vdAdmin;
    private final Timestamp createdAt;
    private final Timestamp updatedAt;

    private WorldDataRow(UUID playerUUID, String world, int vd, int vdAdmin, Timestamp createdAt, Timestamp updatedAt) {
        this.playerUUID = playerUUID;
        this.world = world;
        this.vd = vd;
        this.vdAdmin = vdAdmin;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** Returns the fromResultSet value.
     * @param resultSet parameter used by this operation
     * @return the result of this operation
     */
    public static WorldDataRow fromResultSet(ResultSet resultSet) throws SQLException {
        return new WorldDataRow(
                UUID.fromString(resultSet.getString("player_uuid")),
                resultSet.getString("world"),
                resultSet.getInt("vd"),
                resultSet.getInt("vd_admin"),
                resultSet.getTimestamp("created_at"),
                resultSet.getTimestamp("updated_at")
        );
    }

    /** Returns the toString value.
     * @return the result of this operation
     */
    public String toString() {
        return "Data for " + playerUUID + " for world " + world + ": vd " + vd + ", vd_admin " + vdAdmin + ", createdAt " + createdAt + ", updatedAt " + updatedAt + ", updatedAt " + createdAt;
    }

    /** Returns the getPlayerUUID value.
     * @return the result of this operation
     */
    public UUID getPlayerUUID() {
        return playerUUID;
    }

    /** Returns the getWorld value.
     * @return the result of this operation
     */
    public String getWorld() {
        return world;
    }

    /** Returns the getVd value.
     * @return the result of this operation
     */
    public int getVd() {
        return vd;
    }

    /** Returns the getVdAdmin value.
     * @return the result of this operation
     */
    public int getVdAdmin() {
        return vdAdmin;
    }

    /** Returns the getCreatedAt value.
     * @return the result of this operation
     */
    public Timestamp getCreatedAt() {
        return createdAt;
    }

    /** Returns the getUpdatedAt value.
     * @return the result of this operation
     */
    public Timestamp getUpdatedAt() {
        return updatedAt;
    }
}
