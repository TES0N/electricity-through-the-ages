package dev.hector.electricity.client;

import net.minecraft.client.Minecraft;

public final class NeoForgeClient {
    private NeoForgeClient() {
    }

    public static void init(net.neoforged.bus.api.IEventBus modBus) {
        // NeoForge freezes the client registries before the first tick, so screens and the renderer go in while
        // its RegisterEvent holds them open.
        modBus.addListener((net.neoforged.neoforge.registries.RegisterEvent event) -> {
            if (event.getRegistryKey().equals(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN)
                    || event.getRegistryKey().equals(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER)) {
                ClientMenus.registerWhileOpen();
            }
        });
        ClientProgress.setListener(ClientAccess::refreshHandbook);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> dev.hector.electricity.ProbeHooks.clientTick());
        ClientAccess.setHandbookOpener(HandbookOpener::open);
    }

    public static void acceptLevel(int level) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.execute(() -> ClientProgress.accept(level));
        } else {
            ClientProgress.accept(level);
        }
    }
}
