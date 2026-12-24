package dev.wyzebb.playerviewdistancecontroller.models;

/**
 * A saved row of view distance data. Timestamps are kept as text because they are only ever displayed and each
 * database formats them differently.
 *
 * @param world world UUID, or {@code DEFAULT} for data that applies to every world
 * @param vd the player's own preference, or 0 if unset
 * @param vdAdmin distance set by an admin, or 0 if unset
 */
public record WorldDataRow(String world, int vd, int vdAdmin, String createdAt, String updatedAt) {
}
