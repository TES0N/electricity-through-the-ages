package dev.hector.electricity;

import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.network.ElectricityLevelPayload;
import dev.hector.electricity.progress.LevelSync;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.registry.ModMenus;
import dev.hector.electricity.test.EndToEndProbe;
import dev.hector.electricity.test.VisualProbe;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.GenerationStep;

public final class ElectricityThroughTheAgesFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ModContent.create();
        ModContent.BLOCKS.forEach((name, block) -> Registry.register(BuiltInRegistries.BLOCK, ModContent.id(name), block));
        ModContent.ITEMS.forEach((name, item) -> Registry.register(BuiltInRegistries.ITEM, ModContent.id(name), item));
        BlockEntityType<ElectricalBlockEntity> type = Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ModContent.id("electrical"),
                new BlockEntityType<>(ElectricalBlockEntity::new, ModContent.electricalBlocks())
        );
        ModContent.bindElectricalType(type);
        ModContent.bindWireType(Registry.register(
                BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ModContent.id("wire_bundle"),
                new BlockEntityType<>(dev.hector.electricity.wire.WireBundleBlockEntity::new, ModContent.wireBlocks())
        ));
        CreativeModeTab tab = ModContent.decorateTab(FabricCreativeModeTab.builder()).build();
        ModContent.TAB = tab;
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ModContent.id("main"), tab);
        ModMenus.create();
        ModMenus.MENUS.forEach((name, menu) -> Registry.register(BuiltInRegistries.MENU, ModContent.id(name), menu));
        ModMenus.MACHINES.forEach((name, menu) -> Registry.register(BuiltInRegistries.MENU, ModContent.id(name), menu));
        PayloadTypeRegistry.clientboundPlay().register(ElectricityLevelPayload.TYPE, ElectricityLevelPayload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> LevelSync.send(handler.player));
        ServerLifecycleEvents.SERVER_STARTED.register(EndToEndProbe::onStarted);
        ServerLifecycleEvents.SERVER_STARTED.register(VisualProbe::onStarted);
        ServerTickEvents.END_SERVER_TICK.register(EndToEndProbe::onTick);
        ServerTickEvents.END_SERVER_TICK.register(dev.hector.electricity.multiblock.GhostOutline::tick);
        ServerTickEvents.END_SERVER_TICK.register(VisualProbe::onTick);

        ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature> ore = ResourceKey.create(Registries.PLACED_FEATURE, ModContent.id("voltaite_ore"));
        ResourceKey<net.minecraft.world.level.levelgen.placement.PlacedFeature> deep = ResourceKey.create(Registries.PLACED_FEATURE, ModContent.id("deepslate_voltaite_ore"));
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES, ore);
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES, deep);
        CommonClass.init();
    }
}
