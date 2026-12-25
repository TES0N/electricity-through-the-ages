package dev.hector.electricity.item;

import dev.hector.electricity.block.ElectricalBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** A battery, cell, or charging block that shows the charge it kept when it was broken. */
public class StorageItem extends BlockItem {
    public StorageItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        double carried = ElectricalBlockEntity.carriedWattSeconds(stack);
        if (carried >= 0) {
            tooltip.accept(Component.literal(String.format("%.1f Wh stored", carried / 3600.0)));
        }
    }
}
