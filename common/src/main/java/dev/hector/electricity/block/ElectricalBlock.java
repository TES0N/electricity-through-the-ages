package dev.hector.electricity.block;

import dev.hector.electricity.progress.ElectricProgress;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class ElectricalBlock extends Block implements EntityBlock {
    private final String machineId;
    private final dev.hector.electricity.engine.Tier tier;

    public ElectricalBlock(Properties properties, String machineId, dev.hector.electricity.engine.Tier tier) {
        super(properties);
        this.machineId = machineId;
        this.tier = tier;
    }

    public String machineId() {
        return machineId;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ElectricalBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModContent.ELECTRICAL_ENTITY) {
            return null;
        }
        return (tickLevel, pos, tickState, blockEntity) -> ElectricalBlockEntity.tick(tickLevel, pos, (ElectricalBlockEntity) blockEntity);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!(level instanceof ServerLevel serverLevel) || !(placer instanceof ServerPlayer player)) {
            return;
        }
        if (!ElectricProgress.canUse(player, tier)) {
            level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3, 0);
            player.getInventory().placeItemBackInInventory(new ItemStack(this), net.minecraft.util.Prediction.SERVER_ONLY);
            player.sendSystemMessage(Component.literal("Requires Electricity level " + tier.requiredLevel()));
            return;
        }
        ElectricProgress.add(serverLevel, player, 4, "place:" + machineId);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof ElectricalBlockEntity electrical) {
            if (machineId.equals("hand_crank_generator")) {
                electrical.addFuel(80);
            }
            player.sendSystemMessage(Component.literal(electrical.statusLine()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof ElectricalBlockEntity electrical && electrical.acceptFuel(stack)) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.sendSystemMessage(Component.literal("Fueled " + machineId.replace('_', ' ')));
            return InteractionResult.SUCCESS;
        }
        if (blockEntity instanceof ElectricalBlockEntity electrical && machineId.equals("ore_crusher") && dev.hector.electricity.craft.Metalworking.isCrushable(stack)) {
            electrical.crush(player, stack);
            return InteractionResult.SUCCESS;
        }
        if (blockEntity instanceof ElectricalBlockEntity electrical && machineId.equals("nuclear_reactor") && stack.is(item -> item.is(ModContent.id("nuclear_control_rod")))) {
            electrical.insertRod();
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.sendSystemMessage(Component.literal("Control rod inserted. The reactor stays peaceful and only makes heat for a turbine."));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
}
