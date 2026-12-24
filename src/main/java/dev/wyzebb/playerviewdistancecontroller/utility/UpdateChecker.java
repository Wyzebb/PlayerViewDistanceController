package dev.wyzebb.playerviewdistancecontroller.utility;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import static dev.wyzebb.playerviewdistancecontroller.PlayerViewDistanceController.plugin;

/** Compares the running version to the latest release. Runs on its own thread. */
public class UpdateChecker implements Runnable {
    private static final String VERSION_URL = "https://raw.githubusercontent.com/Wyzebb/PlayerViewDistanceController/refs/heads/main/version.txt";

    private static volatile boolean updateAvailable = false;
    private static volatile String latest = "";

    @Override
    public void run() {
        final String current = getPluginVersion();

        if (isExperimental()) {
            plugin.getLogger().warning("You are using an experimental version of PVDC. Proceed with caution!");
            return;
        }

        try {
            final String version = fetchLatestVersion();
            if (compareVersions(version, current) > 0) {
                latest = version;
                updateAvailable = true;
                plugin.getLogger().warning("Plugin is out of date! Please update from v" + current + " to v" + version + "!");
            } else {
                plugin.getLogger().info("Plugin is up to date!");
            }
        } catch (IOException | NumberFormatException e) {
            plugin.getLogger().warning("Unable to check for updates: " + e.getMessage());
        }
    }

    private static String fetchLatestVersion() throws IOException {
        final HttpURLConnection connection = (HttpURLConnection) new URL(VERSION_URL).openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);

        if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
            throw new IOException("HTTP response code " + connection.getResponseCode());
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            final String version = reader.readLine();
            if (version == null || version.isBlank()) throw new IOException("The version file is empty");
            return version.trim();
        }
    }

    /** Compares versions such as 2.3.3 and 3.0 by number. Anything after a dash is ignored. */
    static int compareVersions(String first, String second) {
        final String[] firstParts = first.split("-", 2)[0].split("\\.");
        final String[] secondParts = second.split("-", 2)[0].split("\\.");

        for (int i = 0; i < Math.max(firstParts.length, secondParts.length); i++) {
            final int firstPart = i < firstParts.length ? Integer.parseInt(firstParts[i]) : 0;
            final int secondPart = i < secondParts.length ? Integer.parseInt(secondParts[i]) : 0;
            if (firstPart != secondPart) return Integer.compare(firstPart, secondPart);
        }
        return 0;
    }

    public static boolean isUpdateAvailable() {
        return updateAvailable;
    }

    public static boolean isExperimental() {
        return getPluginVersion().contains("-EXPERIMENTAL");
    }

    public static String getLatestVersion() {
        return latest;
    }

    public static String getPluginVersion() {
        return plugin.getDescription().getVersion();
    }
}
