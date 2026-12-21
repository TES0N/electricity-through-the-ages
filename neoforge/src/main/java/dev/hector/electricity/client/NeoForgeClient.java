package dev.hector.electricity.client;

import net.minecraft.client.Minecraft;

public final class NeoForgeClient {
    private NeoForgeClient() {
    }

    public static void init() {
        ClientMenus.register();
        ClientProgress.setListener(ClientAccess::refreshHandbook);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> ClientCheck.tick());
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
