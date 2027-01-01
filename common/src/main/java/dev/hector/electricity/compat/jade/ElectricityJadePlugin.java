package dev.hector.electricity.compat.jade;

import dev.hector.electricity.block.ElectricalBlock;
import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.engine.Taps;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.wire.WireBundleBlock;
import dev.hector.electricity.wire.WireBundleBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Optional Jade support: machine status with missing-wire warnings in yellow, tap settings, and the wires in a
 * wire block. Loaded by Jade only when it is installed (Fabric entrypoint "jade", NeoForge @WailaPlugin).
 */
@WailaPlugin
public final class ElectricityJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(MachineProvider.INSTANCE, ElectricalBlock.class);
        registration.registerBlockComponent(WireProvider.INSTANCE, WireBundleBlock.class);
    }

    /** Lines Jade shows for a machine status; warnings after " | " come out yellow. Public for tests. */
    public static java.util.List<Component> machineLines(ElectricalBlockEntity machine) {
        java.util.List<Component> lines = new java.util.ArrayList<>();
        String[] parts = machine.status().split(" \\| ");
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            boolean warning = i > 0 || part.startsWith("Missing") || part.startsWith("Insulation") || part.startsWith("Legacy");
            lines.add(Component.literal((warning ? "! " : "") + part)
                    .withStyle(warning ? ChatFormatting.YELLOW : part.startsWith("Running") ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        if (Taps.hasTaps(machine.machineId())) {
            lines.add(Component.literal("Setting: " + Taps.describe(machine.machineId(), machine.tap()) + " (engineer's hammer to change)")
                    .withStyle(ChatFormatting.AQUA));
        }
        return lines;
    }

    enum MachineProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlockEntity() instanceof ElectricalBlockEntity machine) {
                tooltip.addAll(machineLines(machine));
            }
        }

        @Override
        public Identifier getUid() {
            return ModContent.id("machine_status");
        }
    }

    /** A conductor color that reads on Jade's dark tooltip: black wires (DC minus, L2) are shown light grey. */
    static int readable(int argb) {
        int r = argb >> 16 & 0xFF;
        int g = argb >> 8 & 0xFF;
        int b = argb & 0xFF;
        int luma = (r * 299 + g * 587 + b * 114) / 1000;
        if (luma < 60) {
            return 0xB8B8C0;
        }
        return Math.min(255, r + 0x20) << 16 | Math.min(255, g + 0x20) << 8 | Math.min(255, b + 0x20);
    }

    enum WireProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlockEntity() instanceof WireBundleBlockEntity bundle) {
                for (int lane : bundle.lanes().starts()) {
                    var wire = bundle.lanes().at(lane);
                    tooltip.add(Component.literal(wire.conductor().symbol() + "  " + wire.conductor().title() + ", "
                                    + wire.gauge().title().toLowerCase() + " (" + wire.gauge().ratingText() + ")")
                            .withColor(readable(wire.conductor().color())));
                }
                int free = bundle.lanes().choose(dev.hector.electricity.engine.WireGauge.LOW, -1) < 0 ? 0 : 1;
                if (free == 0) {
                    tooltip.add(Component.literal("Full").withStyle(ChatFormatting.GRAY));
                }
            }
        }

        @Override
        public Identifier getUid() {
            return ModContent.id("wires");
        }
    }
}
