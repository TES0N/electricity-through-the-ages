package dev.hector.electricity.platform.services;

import net.minecraft.server.level.ServerPlayer;

public interface IPlatformHelper {
    String getPlatformName();

    boolean isModLoaded(String modId);

    boolean isDevelopmentEnvironment();

    default String getEnvironmentName() {
        return isDevelopmentEnvironment() ? "development" : "production";
    }

    default void sendElectricityLevel(ServerPlayer player, int level) {
    }
}
