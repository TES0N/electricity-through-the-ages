package dev.hector.electricity.registry;

import dev.hector.electricity.engine.Tier;
import dev.hector.electricity.menu.StationMenu;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModMenus {
    public static final Map<String, MenuType<StationMenu>> MENUS = new LinkedHashMap<>();

    private ModMenus() {
    }

    public static void create() {
        if (!MENUS.isEmpty()) {
            return;
        }
        for (String blockId : stations()) {
            String station = ModContent.stationName(blockId);
            Tier tier = ModContent.tierOf(blockId);
            MenuType<StationMenu>[] holder = new MenuType[1];
            holder[0] = new MenuType<>(
                    (containerId, inventory) -> new StationMenu(
                            holder[0],
                            containerId,
                            inventory,
                            station,
                            tier,
                            blockId,
                            ContainerLevelAccess.NULL
                    ),
                    FeatureFlags.VANILLA_SET
            );
            MENUS.put(blockId, holder[0]);
        }
    }

    public static String[] stations() {
        return new String[] {
                "voltaic_bench",
                "dynamo_workbench",
                "alternator_workbench",
                "converter_workbench",
                "modern_electrical_station"
        };
    }
}
