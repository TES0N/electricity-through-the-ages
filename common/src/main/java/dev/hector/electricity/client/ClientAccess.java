package dev.hector.electricity.client;

public final class ClientAccess {
    private static Runnable handbookOpener = () -> {
    };

    private ClientAccess() {
    }

    public static void setHandbookOpener(Runnable opener) {
        handbookOpener = opener;
    }

    public static void openHandbook() {
        handbookOpener.run();
    }

    public static void openMachine(net.minecraft.core.BlockPos pos) {
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.setScreenAndShow(new MachineScreen(pos));
        }
    }

    public static void refreshHandbook() {
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft != null && minecraft.gui.screen() instanceof HandbookScreen screen) {
            screen.showLevel(ClientProgress.level());
        }
    }
}
