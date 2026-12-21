package dev.hector.electricity.client;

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

    private ClientMenus() {
    }

    @SuppressWarnings("unchecked")
    public static void register() {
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
        registered = ready == ModMenus.stations().length;
    }

    public static boolean screensReady() {
        for (String blockId : ModMenus.stations()) {
            ResourceKey<MenuScreens.ScreenConstructor<?, ?>> key = ResourceKey.create(ClientRegistries.MENU_SCREEN, ModContent.id(blockId));
            if (BuiltInClientRegistries.MENU_SCREEN.getValue(key) == null) {
                return false;
            }
        }
        return true;
    }

    private static final class StationScreenFactory implements MenuScreens.ScreenConstructor<StationMenu, StationScreen> {
        @Override
        public StationScreen create(StationMenu menu, Inventory inventory, Component title) {
            return new StationScreen(menu, inventory, title);
        }
    }
}
