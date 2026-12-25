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

    private static net.minecraft.core.BlockPos usedMachine = net.minecraft.core.BlockPos.ZERO;

    /** Remembers which block the player used, so that the screen the server opens can show its readings. */
    public static void useMachine(net.minecraft.core.BlockPos pos) {
        usedMachine = pos.immutable();
    }

    public static net.minecraft.core.BlockPos usedMachine() {
        return usedMachine;
    }

    public static void refreshHandbook() {
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft != null && minecraft.gui.screen() instanceof HandbookScreen screen) {
            screen.showLevel(ClientProgress.level());
        }
    }
}
