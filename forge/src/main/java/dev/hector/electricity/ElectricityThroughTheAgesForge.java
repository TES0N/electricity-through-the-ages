package dev.hector.electricity;

import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.progress.LevelSync;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.registry.ModMenus;
import dev.hector.electricity.test.EndToEndProbe;
import dev.hector.electricity.test.VisualProbe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

@Mod(Constants.MOD_ID)
public final class ElectricityThroughTheAgesForge {
    public ElectricityThroughTheAgesForge(FMLJavaModLoadingContext context) {
        var modBus = context.getModBusGroup();
        DeferredRegister<net.minecraft.world.level.block.Block> blocks = DeferredRegister.create(Registries.BLOCK, Constants.MOD_ID);
        DeferredRegister<net.minecraft.world.item.Item> items = DeferredRegister.create(Registries.ITEM, Constants.MOD_ID);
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
        RegistryObject<BlockEntityType<ElectricalBlockEntity>> electrical = blockEntities.register(
                "electrical",
                () -> {
                    ModContent.create();
                    return new BlockEntityType<>(ElectricalBlockEntity::new, ModContent.electricalBlocks());
                }
        );
        RegistryObject<BlockEntityType<dev.hector.electricity.wire.WireBundleBlockEntity>> wires = blockEntities.register(
                "wire_bundle",
                () -> {
                    ModContent.create();
                    return new BlockEntityType<>(dev.hector.electricity.wire.WireBundleBlockEntity::new, ModContent.wireBlocks());
                }
        );
        tabs.register("main", () -> {
            ModContent.create();
            return ModContent.createTab();
        });

        blocks.register(modBus);
        items.register(modBus);
        blockEntities.register(modBus);
        tabs.register(modBus);
        menus.register(modBus);
        ForgeNetwork.register();
        net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent.BUS.addListener(event ->
                dev.hector.electricity.craft.Metalworking.keepToolThroughForgeCraft(
                        event.getEntity(),
                        event.getContainer(),
                        event.getCrafting()
                )
        );
        net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                LevelSync.send(player);
            }
        });
        net.minecraftforge.event.server.ServerStartedEvent.BUS.addListener(event -> EndToEndProbe.onStarted(event.getServer()));
        net.minecraftforge.event.server.ServerStartedEvent.BUS.addListener(event -> VisualProbe.onStarted(event.getServer()));
        net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(event -> EndToEndProbe.onTick(event.server()));
        net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(event -> dev.hector.electricity.multiblock.GhostOutline.tick(event.server()));
        net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(event -> VisualProbe.onTick(event.server()));
        FMLCommonSetupEvent.getBus(modBus).addListener(event -> ModContent.bindElectricalType(electrical.get()));
        FMLCommonSetupEvent.getBus(modBus).addListener(event -> ModContent.bindWireType(wires.get()));

        if (FMLEnvironment.dist == Dist.CLIENT) {
            dev.hector.electricity.client.ForgeClient.init(modBus);
        }
        FMLCommonSetupEvent.getBus(modBus).addListener(event -> CommonClass.init());
    }
}
