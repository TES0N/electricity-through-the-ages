package dev.hector.electricity.platform;

import dev.hector.electricity.network.ElectricityLevelPayload;
import dev.hector.electricity.platform.services.IPlatformHelper;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

public final class FabricPlatformHelper implements IPlatformHelper {
    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public java.nio.file.Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public void sendElectricityLevel(ServerPlayer player, int level) {
        if (ServerPlayNetworking.canSend(player, ElectricityLevelPayload.PACKET_TYPE)) {
            ServerPlayNetworking.send(player, new ElectricityLevelPayload(level));
        }
    }
}
