package dev.hector.electricity.item;

import dev.hector.electricity.block.ElectricalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;

public class MultimeterItem extends Item {
    public MultimeterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide() || context.getPlayer() == null) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos();
        BlockEntity blockEntity = context.getLevel().getBlockEntity(pos);
        if (blockEntity instanceof ElectricalBlockEntity electrical) {
            context.getPlayer().sendSystemMessage(Component.literal("Multimeter: " + electrical.statusLine()));
        } else {
            context.getPlayer().sendSystemMessage(Component.literal("Multimeter: no electrical reading here."));
        }
        return InteractionResult.SUCCESS;
    }
}
