package dev.hector.electricity;

import dev.hector.electricity.platform.Services;
import dev.hector.electricity.registry.ModContent;

public final class CommonClass {
    private CommonClass() {
    }

    public static void init() {
        ModContent.create();
        dev.hector.electricity.config.ElectricityConfig.load();
        Constants.LOG.info(
                "{} ready on {} ({})",
                Constants.MOD_NAME,
                Services.PLATFORM.getPlatformName(),
                Services.PLATFORM.getEnvironmentName()
        );
    }
}
