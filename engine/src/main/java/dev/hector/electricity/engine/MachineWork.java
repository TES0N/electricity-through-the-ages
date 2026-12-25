package dev.hector.electricity.engine;

/** How much a machine with item slots gets through in one go. */
public final class MachineWork {
    /** Ticks between two batches taken from the input slot. */
    public static final int TICKS = Smelting.COOLDOWN_TICKS;

    private MachineWork() {
    }

    /** Input items to use now: no more than wait, than one batch, or than the output slot has room for. */
    public static int amount(int waiting, int batch, int room, int madePerItem) {
        return Math.max(0, Math.min(Math.min(waiting, batch), room / madePerItem));
    }
}
