package dev.hector.electricity.nuclear;

import dev.hector.electricity.engine.NuclearCompat;
import dev.hector.electricity.platform.Services;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

public final class NuclearState {
    private NuclearState() {
    }

    public static boolean enabled() {
        List<String> mods = new ArrayList<>();
        for (String id : dev.hector.electricity.engine.Catalogs.NUCLEAR_MOD_IDS) {
            if (Services.PLATFORM.isModLoaded(id)) {
                mods.add(id);
            }
        }
        return NuclearCompat.enabled(mods, uraniumPresent());
    }

    public static boolean enabled(ServerLevel level) {
        return enabled();
    }

    private static boolean uraniumPresent() {
        TagKey<Item> tag = TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/uranium"));
        for (var holder : BuiltInRegistries.ITEM.holders()) {
            if (holder.is(tag)) {
                return true;
            }
        }
        return BuiltInRegistries.ITEM.containsKey(Identifier.fromNamespaceAndPath("mekanism", "ingot_uranium"));
    }
}
