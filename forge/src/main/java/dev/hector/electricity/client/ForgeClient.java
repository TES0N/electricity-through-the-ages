package dev.hector.electricity.client;

import net.minecraft.client.Minecraft;

public final class ForgeClient {
    private ForgeClient() {
    }

    public static void init() {
        ClientMenus.register();
        ClientProgress.setListener(ClientAccess::refreshHandbook);
        net.minecraftforge.event.TickEvent.ClientTickEvent.Post.BUS.addListener(event -> ClientCheck.tick());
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
