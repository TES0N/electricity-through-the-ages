package dev.hector.electricity.registry;

import dev.hector.electricity.Constants;
import dev.hector.electricity.block.ElectricalBlock;
import dev.hector.electricity.block.MultiblockPartBlock;
import dev.hector.electricity.block.StationBlock;
import dev.hector.electricity.multiblock.Multiblocks;
import dev.hector.electricity.engine.Catalogs;
import dev.hector.electricity.engine.RecipeCatalog;
import dev.hector.electricity.engine.Tier;
import dev.hector.electricity.item.HandbookItem;
import dev.hector.electricity.item.MultimeterItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ModContent {
    public static final List<String> BLOCK_IDS = List.of(
            "voltaite_ore", "deepslate_voltaite_ore", "voltaite_block", "raw_voltaite_block",
            "voltaic_bench", "dynamo_workbench", "alternator_workbench", "converter_workbench", "modern_electrical_station",
            "copper_wire_block", "insulated_copper_wire_block", "rubber_insulated_wire_block", "voltaite_wire_block", "high_voltage_cable",
            "dc_cable", "ac_single_phase_cable", "ac_three_phase_cable",
            "voltaic_pile", "galvanic_cell", "daniell_cell", "lead_acid_battery", "nickel_iron_battery", "nickel_cadmium_battery",
            "nickel_metal_hydride_battery", "lithium_ion_battery", "lithium_iron_phosphate_bank",
            "hand_crank_generator", "steam_dynamo", "compound_steam_dynamo", "steam_turbine",
            "water_wheel_dynamo", "water_turbine", "windmill_dynamo", "wind_alternator", "modern_wind_turbine",
            "selenium_solar_cell", "silicon_solar_panel", "modern_solar_panel", "high_efficiency_solar_array",
            "early_gas_generator", "gas_engine_generator", "modern_gas_generator",
            "early_combustion_generator", "diesel_generator", "modern_combustion_generator",
            "gas_turbine", "combined_cycle_turbine", "alternator",
            "arc_lamp", "electric_bell", "knife_switch", "simple_fuse", "early_fuse",
            "dc_motor", "electric_furnace", "ore_crusher", "dc_distribution_box",
            "step_up_transformer", "step_down_transformer", "transmission_pylon", "ac_induction_motor",
            "circuit_breaker", "ac_distribution_panel", "street_light",
            "rectifier", "inverter", "rotary_converter", "universal_motor", "charging_station",
            "voltage_regulator", "surge_protector", "grid_controller", "hvdc_converter", "sensor",
            "wireless_charging_pad", "nuclear_reactor",
            "phase_converter", "isolation_transformer", "dc_dc_converter", "wire_bundle",
            "steel_machine_casing", "copper_coil_block", "boiler_firebox", "exhaust_stack",
            "radiator_vent", "exhaust_pipe", "engine_block", "steel_tower_post"
    );

    /** Blocks that have an item. The wire space is placed by the wire items instead. */
    public static final List<String> BLOCK_ITEM_IDS = BLOCK_IDS.stream().filter(id -> !id.equals("wire_bundle")).toList();

    public static final List<String> ITEM_IDS = withWires(List.of(
            "raw_voltaite", "voltaite_dust", "voltaite_ingot", "voltaite_plate", "copper_plate", "iron_plate",
            "copper_wire", "voltaite_wire", "insulated_copper_wire", "rubber_insulated_wire",
            "rubber", "lead_ingot", "copper_coil", "magnet", "electromagnet",
            "diode", "transistor", "circuit_board", "engineers_hammer", "wire_cutters",
            "multimeter", "electrician_handbook", "nuclear_control_rod", "portable_battery"
    ));

    private static List<String> withWires(List<String> items) {
        List<String> all = new ArrayList<>(items);
        all.addAll(dev.hector.electricity.wire.WireIds.ALL);
        return List.copyOf(all);
    }

    /** Creative tab order: ores, tools, metal parts, stations, batteries, generators, distribution, machines. */
    private static final List<String> TAB_SPEC = List.of(
            "voltaite_ore", "deepslate_voltaite_ore", "raw_voltaite", "raw_voltaite_block", "voltaite_dust",
            "voltaite_ingot", "voltaite_block",
            "engineers_hammer", "wire_cutters", "electrician_handbook", "multimeter", "portable_battery",
            "copper_plate", "iron_plate", "voltaite_plate",
            "copper_wire", "voltaite_wire", "insulated_copper_wire", "rubber_insulated_wire",
            "rubber", "lead_ingot", "copper_coil", "magnet", "electromagnet",
            "diode", "transistor", "circuit_board", "nuclear_control_rod",
            "voltaic_bench", "dynamo_workbench", "alternator_workbench", "converter_workbench", "modern_electrical_station",
            "voltaic_pile", "galvanic_cell", "daniell_cell", "lead_acid_battery", "nickel_iron_battery", "nickel_cadmium_battery",
            "nickel_metal_hydride_battery", "lithium_ion_battery", "lithium_iron_phosphate_bank",
            "hand_crank_generator", "steam_dynamo", "compound_steam_dynamo", "steam_turbine",
            "water_wheel_dynamo", "water_turbine", "windmill_dynamo", "wind_alternator", "modern_wind_turbine",
            "selenium_solar_cell", "silicon_solar_panel", "modern_solar_panel", "high_efficiency_solar_array",
            "early_gas_generator", "gas_engine_generator", "modern_gas_generator",
            "early_combustion_generator", "diesel_generator", "modern_combustion_generator",
            "gas_turbine", "combined_cycle_turbine", "alternator",
            "@wires",
            "transmission_pylon", "knife_switch", "simple_fuse", "early_fuse",
            "dc_distribution_box", "ac_distribution_panel", "circuit_breaker",
            "step_up_transformer", "step_down_transformer", "isolation_transformer", "rectifier", "inverter", "rotary_converter",
            "phase_converter", "dc_dc_converter",
            "voltage_regulator", "surge_protector", "grid_controller", "hvdc_converter",
            "arc_lamp", "electric_bell", "street_light", "dc_motor", "ac_induction_motor", "universal_motor",
            "electric_furnace", "ore_crusher", "charging_station", "sensor", "wireless_charging_pad", "nuclear_reactor",
            "steel_machine_casing", "copper_coil_block", "boiler_firebox", "exhaust_stack",
            "radiator_vent", "exhaust_pipe", "engine_block", "steel_tower_post"
    );

    /** Creative tab order; the "@wires" slot expands to every separate wire. */
    public static final List<String> TAB_ORDER = TAB_SPEC.stream()
            .flatMap(id -> id.equals("@wires") ? dev.hector.electricity.wire.WireIds.ALL.stream() : java.util.stream.Stream.of(id))
            .toList();

    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public static BlockEntityType<dev.hector.electricity.block.ElectricalBlockEntity> ELECTRICAL_ENTITY;
    public static BlockEntityType<dev.hector.electricity.wire.WireBundleBlockEntity> WIRE_ENTITY;
    public static CreativeModeTab TAB;

    private ModContent() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, path);
    }

    public static void create() {
        if (!BLOCKS.isEmpty()) {
            return;
        }
        for (String blockId : BLOCK_IDS) {
            BLOCKS.put(blockId, createBlock(blockId));
        }
        for (String itemId : ITEM_IDS) {
            ITEMS.put(itemId, createItem(itemId));
        }
        for (String blockId : BLOCK_ITEM_IDS) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(blockId));
            Item.Properties itemProperties = new Item.Properties().setId(key).useBlockDescriptionPrefix();
            if (dev.hector.electricity.cable.CablePorts.kindOfCable(blockId) != null) {
                ITEMS.put(blockId, new dev.hector.electricity.item.CableItem(
                        BLOCKS.get(blockId),
                        itemProperties,
                        dev.hector.electricity.cable.CablePorts.kindOfCable(blockId)
                ));
            } else if (Catalogs.findBattery(blockId) != null || dev.hector.electricity.engine.PortableCharge.isStation(blockId)) {
                ITEMS.put(blockId, new dev.hector.electricity.item.StorageItem(BLOCKS.get(blockId), itemProperties));
            } else if (dev.hector.electricity.engine.Structures.guideFor(blockId) != null) {
                ITEMS.put(blockId, new dev.hector.electricity.item.MultiblockItem(BLOCKS.get(blockId), itemProperties, blockId));
            } else {
                ITEMS.put(blockId, new BlockItem(BLOCKS.get(blockId), itemProperties));
            }
        }
    }

    public static void bindWireType(BlockEntityType<dev.hector.electricity.wire.WireBundleBlockEntity> type) {
        WIRE_ENTITY = type;
    }

    public static Set<Block> wireBlocks() {
        return Set.of(BLOCKS.get("wire_bundle"));
    }

    public static void bindElectricalType(BlockEntityType<dev.hector.electricity.block.ElectricalBlockEntity> type) {
        ELECTRICAL_ENTITY = type;
    }

    public static Set<Block> electricalBlocks() {
        Set<Block> blocks = new LinkedHashSet<>();
        for (String blockId : BLOCK_IDS) {
            if (BLOCKS.get(blockId) instanceof ElectricalBlock) {
                blocks.add(BLOCKS.get(blockId));
            }
        }
        return blocks;
    }

    public static CreativeModeTab.Builder decorateTab(CreativeModeTab.Builder builder) {
        return builder
                .title(Component.translatable("itemGroup." + Constants.MOD_ID))
                .icon(() -> new ItemStack(ITEMS.get("voltaite_ingot")))
                .displayItems((parameters, output) -> {
                    for (String id : TAB_ORDER) {
                        Item item = ITEMS.get(id);
                        if (item != null) {
                            output.accept(item);
                        }
                    }
                });
    }

    public static CreativeModeTab createTab() {
        TAB = decorateTab(CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)).build();
        return TAB;
    }

    public static Tier tierOf(String blockId) {
        return switch (blockId) {
            case "dynamo_workbench" -> Tier.EARLY_DC;
            case "alternator_workbench" -> Tier.AC_POWER;
            case "converter_workbench" -> Tier.CONVERSION;
            case "modern_electrical_station" -> Tier.MODERN;
            default -> RecipeCatalog.RECIPES.stream()
                    .filter(recipe -> recipe.resultId().equals(blockId))
                    .map(recipe -> recipe.tier())
                    .findFirst()
                    .orElse(Tier.FIRST_SOURCES);
        };
    }

    public static String stationName(String blockId) {
        return switch (blockId) {
            case "voltaic_bench" -> "Voltaic Bench";
            case "dynamo_workbench" -> "Dynamo Workbench";
            case "alternator_workbench" -> "Alternator Workbench";
            case "converter_workbench" -> "Converter Workbench";
            case "modern_electrical_station" -> "Modern Electrical Station";
            default -> blockId;
        };
    }

    private static Block createBlock(String blockId) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(blockId));
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .setId(key)
                .mapColor(MapColor.STONE)
                .strength(blockId.endsWith("voltaite_ore") ? 3.0f : 2.0f)
                .sound(BlockSoundSets.METAL);
        if (blockId.endsWith("voltaite_ore")) {
            properties = properties.requiresCorrectToolForDrops().mapColor(MapColor.COLOR_GREEN);
            return new Block(properties);
        }
        if (blockId.endsWith("bench") || blockId.equals("modern_electrical_station") || blockId.equals("voltaic_bench")) {
            return new StationBlock(properties.sound(BlockSoundSets.WOOD).noOcclusion(), blockId, stationName(blockId), tierOf(blockId));
        }
        if (blockId.equals("wire_bundle")) {
            return new dev.hector.electricity.wire.WireBundleBlock(properties.noOcclusion().dynamicShape().noCollision().strength(0.3f).mapColor(MapColor.METAL));
        }
        if (blockId.equals("voltaite_block") || blockId.equals("raw_voltaite_block")) {
            return new Block(properties.mapColor(MapColor.COLOR_GREEN));
        }
        if (dev.hector.electricity.cable.CablePorts.kindOfCable(blockId) != null) {
            ElectricalBlock.prepare(false);
            return new dev.hector.electricity.block.CableBlock(
                    properties.noOcclusion().mapColor(MapColor.METAL),
                    blockId,
                    tierOf(blockId),
                    dev.hector.electricity.cable.CablePorts.kindOfCable(blockId),
                    dev.hector.electricity.cable.CablePorts.isLegacyCable(blockId)
            );
        }
        if (isMultiblockPart(blockId)) {
            boolean litPart = blockId.equals("boiler_firebox") || blockId.equals("exhaust_stack")
                    || blockId.equals("radiator_vent") || blockId.equals("exhaust_pipe") || blockId.equals("copper_coil_block");
            MultiblockPartBlock.prepare(litPart);
            BlockBehaviour.Properties partProperties = properties.noOcclusion().mapColor(MapColor.METAL);
            if (litPart) {
                partProperties = partProperties.lightLevel(state -> state.getValue(MultiblockPartBlock.LIT) ? 10 : 0);
            }
            return new MultiblockPartBlock(partProperties, blockId);
        }
        boolean lamp = blockId.equals("arc_lamp") || blockId.equals("street_light");
        boolean litMachine = lamp || Multiblocks.isGenerator(blockId);
        ElectricalBlock.prepare(litMachine);
        BlockBehaviour.Properties machineProperties = properties;
        if (needsOpenModel(blockId)) {
            machineProperties = machineProperties.noOcclusion();
        }
        if (litMachine) {
            machineProperties = machineProperties.lightLevel(state -> state.getValue(ElectricalBlock.LIT) ? (lamp ? 15 : 11) : 0);
        }
        return new ElectricalBlock(machineProperties, blockId, tierOf(blockId));
    }

    private static boolean isMultiblockPart(String blockId) {
        return blockId.equals("steel_machine_casing") || blockId.equals("copper_coil_block") || blockId.equals("boiler_firebox")
                || blockId.equals("exhaust_stack") || blockId.equals("radiator_vent") || blockId.equals("exhaust_pipe")
                || blockId.equals("engine_block") || blockId.equals("steel_tower_post");
    }

    private static boolean needsOpenModel(String blockId) {
        return blockId.endsWith("wire_block") || blockId.equals("high_voltage_cable") || blockId.endsWith("_cable")
                || blockId.equals("transmission_pylon") || blockId.contains("solar")
                || Multiblocks.isGenerator(blockId) || blockId.equals("ore_crusher") || blockId.equals("electric_furnace")
                || blockId.equals("dc_motor") || blockId.equals("ac_induction_motor") || blockId.equals("arc_lamp")
                || blockId.equals("street_light") || blockId.equals("electric_bell")
                || blockId.equals("charging_station");
    }

    private static Item createItem(String itemId) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(itemId));
        Item.Properties properties = new Item.Properties().setId(key);
        dev.hector.electricity.engine.WireLanes.Wire wire = dev.hector.electricity.wire.WireIds.parse(itemId);
        if (wire != null) {
            return new dev.hector.electricity.wire.WireItem(properties, wire.conductor(), wire.gauge());
        }
        if (itemId.equals("electrician_handbook")) {
            return new HandbookItem(properties.stacksTo(1));
        }
        if (itemId.equals("multimeter")) {
            return new MultimeterItem(properties.stacksTo(1));
        }
        if (itemId.equals("portable_battery")) {
            // The durability bar shows the charge.
            return new Item(properties.durability(dev.hector.electricity.engine.PortableCharge.UNITS).stacksTo(1));
        }
        if (itemId.equals("engineers_hammer") || itemId.equals("wire_cutters")) {
            Item tool = new Item(properties.durability(128).stacksTo(1));
            return tool;
        }
        return new Item(properties);
    }

    public static List<Item> allItems() {
        return new ArrayList<>(ITEMS.values());
    }

    public static boolean isKnownMachine(String id) {
        return Catalogs.GENERATORS.stream().anyMatch(generator -> generator.id().equals(id))
                || Catalogs.BATTERIES.stream().anyMatch(battery -> battery.id().equals(id));
    }
}
