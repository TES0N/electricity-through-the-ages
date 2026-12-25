package dev.hector.electricity.item;

import dev.hector.electricity.engine.Structures;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** A controller or frame block. Its tooltip names the machine it belongs to and points at the 3D build guide. */
public class MultiblockItem extends BlockItem {
    private final String blockId;

    public MultiblockItem(Block block, Properties properties, String blockId) {
        super(block, properties);
        this.blockId = blockId;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        var names = Structures.usedIn(blockId);
        if (names.isEmpty()) {
            return;
        }
        String prefix = Structures.isController(blockId) ? "Controller of: " : "Part of: ";
        tooltip.accept(Component.literal(prefix + String.join(", ", names)).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.literal("Press G for the 3D build guide").withStyle(ChatFormatting.DARK_AQUA));
    }
}
