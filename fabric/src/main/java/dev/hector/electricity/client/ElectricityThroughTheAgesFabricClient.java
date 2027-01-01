package dev.hector.electricity.client;

import dev.hector.electricity.network.ElectricityLevelPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ElectricityThroughTheAgesFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientMenus.register();
        ClientProgress.setListener(ClientAccess::refreshHandbook);
        ClientPlayNetworking.registerGlobalReceiver(ElectricityLevelPayload.PACKET_TYPE, (payload, context) ->
                context.client().execute(() -> ClientProgress.accept(payload.level()))
        );
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientProgress.clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> dev.hector.electricity.ProbeHooks.clientTick());
        ClientAccess.setHandbookOpener(HandbookOpener::open);
    }
}
