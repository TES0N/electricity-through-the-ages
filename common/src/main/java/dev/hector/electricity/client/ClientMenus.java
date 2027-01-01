package dev.hector.electricity.client;

import dev.hector.electricity.menu.MachineMenu;
import dev.hector.electricity.menu.StationMenu;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.registry.ModMenus;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

public final class ClientMenus {
    private static boolean registered;
    private static boolean gaveUp;

    private ClientMenus() {
    }

    /**
     * Registers the screens and the renderer while the loader holds the client registries open (NeoForge's
     * RegisterEvent). Loaders that freeze those registries before the first tick must call this.
     */
    public static void registerWhileOpen() {
        registerScreens();
        registerRenderer(true);
    }

    public static void register() {
        if (gaveUp) {
            return;
        }
        try {
            registerScreens();
            registerRenderer(false);
        } catch (IllegalStateException frozen) {
            // A frozen client registry: retrying every tick would only throw again.
            gaveUp = true;
            dev.hector.electricity.Constants.LOG.error("Could not register Electricity Through the Ages screens: {}", frozen.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static void registerScreens() {
        if (registered) {
            return;
        }
        int ready = 0;
        for (String blockId : ModMenus.stations()) {
            MenuType<StationMenu> type = (MenuType<StationMenu>) BuiltInRegistries.MENU.getValue(ModContent.id(blockId));
            if (type == null) {
                continue;
            }
            ResourceKey<MenuScreens.ScreenConstructor<?, ?>> key = ResourceKey.create(ClientRegistries.MENU_SCREEN, ModContent.id(blockId));
            if (BuiltInClientRegistries.MENU_SCREEN.getValue(key) == null) {
                // Each station needs its own constructor object. The client registry rejects a reused value.
                Registry.register(BuiltInClientRegistries.MENU_SCREEN, key, new StationScreenFactory());
            }
            ready++;
        }
        for (String name : ModMenus.machineIds()) {
            if (BuiltInRegistries.MENU.getValue(ModContent.id(name)) == null) {
                continue;
            }
            ResourceKey<MenuScreens.ScreenConstructor<?, ?>> key = ResourceKey.create(ClientRegistries.MENU_SCREEN, ModContent.id(name));
            if (BuiltInClientRegistries.MENU_SCREEN.getValue(key) == null) {
                Registry.register(BuiltInClientRegistries.MENU_SCREEN, key, new MachineScreenFactory());
            }
            ready++;
        }
        registered = ready == ModMenus.stations().length + ModMenus.machineIds().length;
    }

    private static boolean rendererRegistered;

    private static void registerRenderer(boolean force) {
        if (rendererRegistered || (!force && ModContent.ELECTRICAL_ENTITY == null)) {
            return;
        }
        try {
            ResourceKey<net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>> key =
                    ResourceKey.create(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, ModContent.id("electrical"));
            if (BuiltInClientRegistries.BLOCK_ENTITY_RENDERER.getValue(key) == null) {
                Registry.register(
                        BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                        key,
                        (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<dev.hector.electricity.block.ElectricalBlockEntity, ElectricalRenderer.State>) context -> new ElectricalRenderer()
                );
            }
            ResourceKey<net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>> wireKey =
                    ResourceKey.create(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, ModContent.id("wire_bundle"));
            if (BuiltInClientRegistries.BLOCK_ENTITY_RENDERER.getValue(wireKey) == null) {
                Registry.register(
                        BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                        wireKey,
                        (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<dev.hector.electricity.wire.WireBundleBlockEntity, WireRenderer.State>) context -> new WireRenderer()
                );
            }
            rendererRegistered = BuiltInClientRegistries.BLOCK_ENTITY_RENDERER.getValue(key) != null
                    && BuiltInClientRegistries.BLOCK_ENTITY_RENDERER.getValue(wireKey) != null;
        } catch (Throwable error) {
            error.printStackTrace();
        }
    }

    public static boolean screensReady() {
        for (String blockId : ModMenus.stations()) {
            ResourceKey<MenuScreens.ScreenConstructor<?, ?>> key = ResourceKey.create(ClientRegistries.MENU_SCREEN, ModContent.id(blockId));
            if (BuiltInClientRegistries.MENU_SCREEN.getValue(key) == null) {
                return false;
            }
        }
        for (String name : ModMenus.machineIds()) {
            ResourceKey<MenuScreens.ScreenConstructor<?, ?>> key = ResourceKey.create(ClientRegistries.MENU_SCREEN, ModContent.id(name));
            if (BuiltInClientRegistries.MENU_SCREEN.getValue(key) == null) {
                return false;
            }
        }
        return true;
    }

    private static final class MachineScreenFactory implements MenuScreens.ScreenConstructor<MachineMenu, MachineMenuScreen> {
        @Override
        public MachineMenuScreen create(MachineMenu menu, Inventory inventory, Component title) {
            return new MachineMenuScreen(menu, inventory, title);
        }
    }

    private static final class StationScreenFactory implements MenuScreens.ScreenConstructor<StationMenu, StationScreen> {
        @Override
        public StationScreen create(StationMenu menu, Inventory inventory, Component title) {
            return new StationScreen(menu, inventory, title);
        }
    }
}
