package dev.hector.electricity.platform;

import dev.hector.electricity.Constants;
import dev.hector.electricity.platform.services.IPlatformHelper;

import java.util.ServiceLoader;

public final class Services {
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);

    private Services() {
    }

    public static <T> T load(Class<T> clazz) {
        return ServiceLoader.load(clazz, Services.class.getClassLoader())
                .findFirst()
                .orElseThrow(() -> new NullPointerException("Failed to load service for " + clazz.getName()));
    }

    public static void logPlatform() {
        Constants.LOG.debug("Loaded platform {}", PLATFORM.getPlatformName());
    }
}
