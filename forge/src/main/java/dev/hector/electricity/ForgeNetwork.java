package dev.hector.electricity;

import dev.hector.electricity.network.ElectricityLevelPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkProtocol;
import net.minecraftforge.network.PacketDistributor;

public final class ForgeNetwork {
    private static Channel<CustomPacketPayload> channel;

    private ForgeNetwork() {
    }

    public static void register() {
        if (channel != null) {
            return;
        }
        channel = ChannelBuilder.named(Constants.MOD_ID)
                .networkProtocolVersion(1)
                .payloadChannel()
                .protocol(NetworkProtocol.PLAY)
                .clientbound()
                .add(ElectricityLevelPayload.PACKET_TYPE, ElectricityLevelPayload.CODEC, (payload, context) -> {
                    context.enqueueWork(() -> {
                        if (FMLEnvironment.dist == Dist.CLIENT) {
                            dev.hector.electricity.client.ForgeClient.acceptLevel(payload.level());
                        }
                    });
                    context.setPacketHandled(true);
                })
                .build();
    }

    public static void send(ServerPlayer player, int level) {
        if (channel != null) {
            channel.send(new ElectricityLevelPayload(level), PacketDistributor.PLAYER.with(player));
        }
    }
}
