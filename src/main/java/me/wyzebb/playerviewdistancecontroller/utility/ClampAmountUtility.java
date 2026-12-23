package me.wyzebb.playerviewdistancecontroller.utility;

import static me.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

public class ClampAmountUtility {

    private static final int MAX_POSSIBLE = 32;
    private static final int MIN_POSSIBLE = 2;

    /** Returns the getMaxPossible value.
     * @return the result of this operation
     */
    public static int getMaxPossible() {
        return MAX_POSSIBLE;
    }

    /** Returns the getMinPossible value.
     * @return the result of this operation
     */
    public static int getMinPossible() {
        return MIN_POSSIBLE;
    }

    /** Returns the clampChunkValue value.
     * @param amount parameter used by this operation
     * @return the result of this operation
     */
    public static int clampChunkValue(int amount) {
        amount = Math.min(MAX_POSSIBLE, amount);
        amount = Math.max(MIN_POSSIBLE, amount);

        amount = Math.min(plugin.getPluginConfig().getMaxDistance(), amount);
        amount = Math.max(plugin.getPluginConfig().getMinDistance(), amount);

        return amount;
    }

    /** Returns the isNumeric value.
     * @param str parameter used by this operation
     * @return the result of this operation
     */
    public static boolean isNumeric(String str) {
        try {
            Double.parseDouble(str);
            return true;
        } catch(NumberFormatException e){
            return false;
        }
    }
}
