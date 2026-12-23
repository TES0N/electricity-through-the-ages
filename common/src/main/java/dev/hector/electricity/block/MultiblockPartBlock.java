package dev.hector.electricity.block;

import dev.hector.electricity.client.GeneratorEffects;
import dev.hector.electricity.multiblock.Multiblocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public class MultiblockPartBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final ThreadLocal<Boolean> NEXT_LIT = ThreadLocal.withInitial(() -> false);

    private final String partId;
    private final boolean litPart;

    public static void prepare(boolean litPart) {
        NEXT_LIT.set(litPart);
    }

    public MultiblockPartBlock(Properties properties, String partId) {
        super(properties);
        this.partId = partId;
        this.litPart = NEXT_LIT.get();
        NEXT_LIT.set(false);
        if (litPart) {
            registerDefaultState(stateDefinition.any().setValue(LIT, false));
        }
    }

    public String partId() {
        return partId;
    }

    public boolean litPart() {
        return litPart;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        if (NEXT_LIT.get()) {
            builder.add(LIT);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide()) {
            Multiblocks.refreshNearby(level, pos);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        Multiblocks.refreshNearby(level, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (litPart && state.getValue(LIT)) {
            GeneratorEffects.animate(level, pos, partId, random);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(Multiblocks.inspectClicked(level, pos)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hitResult) {
        if (stack.is(item -> item.is(dev.hector.electricity.registry.ModContent.id("engineers_hammer")))) {
            if (!level.isClientSide()) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(Multiblocks.inspectClicked(level, pos)));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
}
