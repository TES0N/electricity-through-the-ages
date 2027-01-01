package dev.hector.electricity.registry;

import dev.hector.electricity.engine.Tier;
import dev.hector.electricity.menu.MachineMenu;
import dev.hector.electricity.menu.StationMenu;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModMenus {
    public static final Map<String, MenuType<StationMenu>> MENUS = new LinkedHashMap<>();
    public static final Map<String, MenuType<MachineMenu>> MACHINES = new LinkedHashMap<>();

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
        for (int slots = 1; slots <= machineIds().length; slots++) {
            int size = slots;
            MenuType<MachineMenu>[] holder = new MenuType[1];
            holder[0] = new MenuType<>(
                    (containerId, inventory) -> new MachineMenu(holder[0], containerId, inventory, new SimpleContainer(size)),
                    FeatureFlags.VANILLA_SET
            );
            MACHINES.put(machineMenu(size), holder[0]);
        }
    }

    /** The menu for a machine with this many slots. */
    public static String machineMenu(int slots) {
        return machineIds()[slots - 1];
    }

    public static String[] machineIds() {
        return new String[] {"fuel_machine", "processing_machine"};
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
