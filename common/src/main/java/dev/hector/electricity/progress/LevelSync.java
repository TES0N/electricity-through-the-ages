package dev.hector.electricity.progress;

import dev.hector.electricity.platform.Services;
import net.minecraft.server.level.ServerPlayer;

public final class LevelSync {
    private LevelSync() {
    }

    public static void send(ServerPlayer player) {
        if (player == null || player.connection == null) {
            return;
        }
        try {
            Services.PLATFORM.sendElectricityLevel(player, ElectricProgress.level(player));
        } catch (RuntimeException ignored) {
            // A test player or a connection that has not finished login cannot receive the packet yet.
        }
    }
}
