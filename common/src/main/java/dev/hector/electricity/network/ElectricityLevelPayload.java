package dev.hector.electricity.network;

import dev.hector.electricity.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server-to-client Electricity level, so the handbook can show the real value on a dedicated server. */
public record ElectricityLevelPayload(int level) implements CustomPacketPayload {
    public static final Type<ElectricityLevelPayload> PACKET_TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "electricity_level")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, ElectricityLevelPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            ElectricityLevelPayload::level,
            ElectricityLevelPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }
}
