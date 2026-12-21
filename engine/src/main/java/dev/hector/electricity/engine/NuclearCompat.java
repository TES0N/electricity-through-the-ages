package dev.hector.electricity.engine;

import java.util.Collection;
import java.util.Locale;

/** Peaceful nuclear compatibility. The reactor is offered only when another mod brings nuclear material. */
public final class NuclearCompat {
    private NuclearCompat() {
    }

    public static boolean enabled(Collection<String> loadedModIds, boolean uraniumItemPresent) {
        if (uraniumItemPresent) {
            return true;
        }
        for (String id : loadedModIds) {
            String normalized = id.toLowerCase(Locale.ROOT);
            if (Catalogs.NUCLEAR_MOD_IDS.contains(normalized) || normalized.contains("nuclear") || normalized.contains("reactor")) {
                return true;
            }
        }
        return false;
    }
}
