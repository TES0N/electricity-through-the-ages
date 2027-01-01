package dev.hector.electricity;

/** Calls the optional test probes when they are present. Release jars leave them out. */
public final class ProbeHooks {
    private ProbeHooks() {
    }

    public static void serverStarted(Object server) {
        call("dev.hector.electricity.test.EndToEndProbe", "onStarted", server);
        call("dev.hector.electricity.test.VisualProbe", "onStarted", server);
    }

    public static void serverTick(Object server) {
        call("dev.hector.electricity.test.EndToEndProbe", "onTick", server);
        call("dev.hector.electricity.test.VisualProbe", "onTick", server);
    }

    public static void clientTick() {
        try {
            Class<?> type = Class.forName("dev.hector.electricity.client.ClientCheck");
            type.getMethod("tick").invoke(null);
        } catch (ClassNotFoundException missing) {
            // Release jar.
        } catch (ReflectiveOperationException error) {
            Constants.LOG.warn("Client check failed", error);
        }
    }

    private static void call(String className, String method, Object server) {
        try {
            Class<?> type = Class.forName(className);
            for (var candidate : type.getMethods()) {
                if (candidate.getName().equals(method) && candidate.getParameterCount() == 1) {
                    candidate.invoke(null, server);
                    return;
                }
            }
        } catch (ClassNotFoundException missing) {
            // Release jar.
        } catch (ReflectiveOperationException error) {
            Constants.LOG.warn("Probe {} failed", className, error);
        }
    }
}
