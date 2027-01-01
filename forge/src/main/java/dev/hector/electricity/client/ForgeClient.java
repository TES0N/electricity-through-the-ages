package dev.hector.electricity.client;

import net.minecraft.client.Minecraft;

public final class ForgeClient {
    private ForgeClient() {
    }

    public static void init(net.minecraftforge.eventbus.api.bus.BusGroup modBus) {
        // Forge freezes the client registries before the first tick, so screens and the renderer go in while its
        // RegisterEvent holds them open.
        net.minecraftforge.registries.RegisterEvent.getBus(modBus).addListener(event -> {
            if (event.getRegistryKey().equals(net.minecraft.client.core.registries.ClientRegistries.MENU_SCREEN)
                    || event.getRegistryKey().equals(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER)) {
                ClientMenus.registerWhileOpen();
            }
        });
        ClientProgress.setListener(ClientAccess::refreshHandbook);
        net.minecraftforge.event.TickEvent.ClientTickEvent.Post.BUS.addListener(event -> dev.hector.electricity.ProbeHooks.clientTick());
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
