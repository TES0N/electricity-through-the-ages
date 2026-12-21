package dev.hector.electricity.client;

import dev.hector.electricity.progress.ElectricProgress;
import net.minecraft.client.Minecraft;

public final class HandbookOpener {
    private HandbookOpener() {
    }

    public static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        int level = ClientProgress.level();
        if (minecraft.player != null && minecraft.getSingleplayerServer() != null) {
            var serverPlayer = minecraft.getSingleplayerServer().getPlayerList().getPlayer(minecraft.player.getUUID());
            if (serverPlayer != null) {
                level = ElectricProgress.level(serverPlayer);
            }
        }
        minecraft.setScreenAndShow(new HandbookScreen(level));
    }
}
