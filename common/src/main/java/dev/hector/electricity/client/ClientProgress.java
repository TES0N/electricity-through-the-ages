package dev.hector.electricity.client;

/** Last Electricity level the server sent to this client. */
public final class ClientProgress {
    private static int level;
    private static Runnable listener = () -> {
    };

    private ClientProgress() {
    }

    public static int level() {
        return level;
    }

    public static void setListener(Runnable next) {
        listener = next == null ? () -> {
        } : next;
    }

    public static void accept(int value) {
        level = Math.max(0, value);
        listener.run();
    }

    public static void clear() {
        level = 0;
    }
}
