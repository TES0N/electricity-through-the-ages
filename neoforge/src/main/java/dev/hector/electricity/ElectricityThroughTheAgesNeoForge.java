package dev.hector.electricity;

import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.network.ElectricityLevelPayload;
import dev.hector.electricity.progress.LevelSync;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.registry.ModMenus;
import dev.hector.electricity.test.EndToEndProbe;
import dev.hector.electricity.test.VisualProbe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Constants.MOD_ID)
public final class ElectricityThroughTheAgesNeoForge {
    public ElectricityThroughTheAgesNeoForge(IEventBus modBus) {
        DeferredRegister.Blocks blocks = DeferredRegister.createBlocks(Constants.MOD_ID);
        DeferredRegister.Items items = DeferredRegister.createItems(Constants.MOD_ID);
        DeferredRegister<BlockEntityType<?>> blockEntities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Constants.MOD_ID);
        DeferredRegister<CreativeModeTab> tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Constants.MOD_ID);
        DeferredRegister<net.minecraft.world.inventory.MenuType<?>> menus = DeferredRegister.create(Registries.MENU, Constants.MOD_ID);
        for (String name : ModContent.BLOCK_IDS) {
            blocks.register(name, () -> {
                ModContent.create();
                return ModContent.BLOCKS.get(name);
            });
        }
        for (String name : ModContent.ITEM_IDS) {
            items.register(name, () -> {
                ModContent.create();
                return ModContent.ITEMS.get(name);
            });
        }
        for (String name : ModContent.BLOCK_ITEM_IDS) {
            items.register(name, () -> {
                ModContent.create();
                return ModContent.ITEMS.get(name);
            });
        }
        for (String name : ModMenus.stations()) {
            menus.register(name, () -> {
                ModMenus.create();
                return ModMenus.MENUS.get(name);
            });
        }
        for (String name : ModMenus.machines()) {
            menus.register(name, () -> {
                ModMenus.create();
                return ModMenus.MACHINES.get(name);
            });
        }
        var electrical = blockEntities.register("electrical", () -> {
            ModContent.create();
            return new BlockEntityType<>(ElectricalBlockEntity::new, ModContent.electricalBlocks());
        });
        var wires = blockEntities.register("wire_bundle", () -> {
            ModContent.create();
            return new BlockEntityType<>(dev.hector.electricity.wire.WireBundleBlockEntity::new, ModContent.wireBlocks());
        });
        tabs.register("main", () -> {
            ModContent.create();
            return ModContent.createTab();
        });

        blocks.register(modBus);
        items.register(modBus);
        blockEntities.register(modBus);
        tabs.register(modBus);
        menus.register(modBus);
        modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(
                ElectricityLevelPayload.TYPE,
                ElectricityLevelPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (FMLEnvironment.getDist() == Dist.CLIENT) {
                        dev.hector.electricity.client.NeoForgeClient.acceptLevel(payload.level());
                    }
                })
        ));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                LevelSync.send(player);
            }
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent event) -> EndToEndProbe.onStarted(event.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent event) -> VisualProbe.onStarted(event.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) -> EndToEndProbe.onTick(event.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) -> dev.hector.electricity.multiblock.GhostOutline.tick(event.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) -> VisualProbe.onTick(event.getServer()));
        modBus.addListener((FMLCommonSetupEvent event) -> ModContent.bindElectricalType(electrical.get()));
        modBus.addListener((FMLCommonSetupEvent event) -> ModContent.bindWireType(wires.get()));

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            dev.hector.electricity.client.NeoForgeClient.init(modBus);
        }
        modBus.addListener((FMLCommonSetupEvent event) -> CommonClass.init());
    }
}
