package dev.wyzebb.playerviewdistancecontroller.integrations;

import org.geysermc.geyser.api.GeyserApi;

import java.util.UUID;

/** Only load this class when Geyser is enabled. */
final class GeyserHook {
    private GeyserHook() {
    }

    static boolean isBedrockPlayer(UUID playerId) {
        return GeyserApi.api().isBedrockPlayer(playerId);
    }
}
