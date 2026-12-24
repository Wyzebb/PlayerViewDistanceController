package dev.wyzebb.playerviewdistancecontroller.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Settings shared by ping-mode.yml and dynamic-mode.yml: how often to check, the distances the mode may set and
 * how many chunks to remove at each ping or MSPT threshold.
 */
public final class PerformanceModeConfig {
    private final boolean enabled;
    private final int min;
    private final int max;
    private final long interval;
    private final Map<Integer, Integer> reductions = new HashMap<>();

    /**
     * @param config loaded mode file
     * @param section section containing the thresholds
     * @param logger where to report thresholds that aren't numbers
     */
    public PerformanceModeConfig(FileConfiguration config, String section, Logger logger) {
        this.enabled = config.getBoolean("enabled", false);
        this.min = config.getInt("min", 2);
        this.max = config.getInt("max", 32);
        this.interval = Math.max(1, config.getLong("interval", 600));

        final ConfigurationSection thresholds = config.getConfigurationSection(section);
        if (thresholds == null) return;

        for (final String key : thresholds.getKeys(false)) {
            try {
                reductions.put(Integer.parseInt(key), thresholds.getInt(key));
            } catch (NumberFormatException e) {
                logger.warning("Ignoring '" + section + "." + key + "' because '" + key + "' is not a whole number");
            }
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** @return ticks between checks */
    public long getInterval() {
        return interval;
    }

    public boolean hasThresholds() {
        return !reductions.isEmpty();
    }

    /** @return the largest reduction whose threshold has been reached, or 0 */
    public int getReduction(double value) {
        int reduction = 0;
        for (final Map.Entry<Integer, Integer> entry : reductions.entrySet()) {
            if (value >= entry.getKey()) reduction = Math.max(reduction, entry.getValue());
        }
        return reduction;
    }

    /** Reduces a distance while respecting this mode's bounds. Never returns more than the original distance. */
    public int apply(int distance, int reduction) {
        return Math.min(distance, Math.max(min, Math.min(max, distance - reduction)));
    }
}
