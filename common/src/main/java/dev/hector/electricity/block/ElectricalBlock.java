package dev.hector.electricity.block;

import dev.hector.electricity.client.ClientAccess;
import dev.hector.electricity.client.GeneratorEffects;
import dev.hector.electricity.engine.Protection;
import dev.hector.electricity.menu.MachineMenu;
import dev.hector.electricity.multiblock.Multiblocks;
import dev.hector.electricity.progress.ElectricProgress;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class ElectricalBlock extends Block implements EntityBlock, WorldlyContainerHolder {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final ThreadLocal<Boolean> NEXT_LIT = ThreadLocal.withInitial(() -> false);

    private final String machineId;
    private final dev.hector.electricity.engine.Tier tier;
    private final boolean litMachine;

    public static void prepare(boolean litMachine) {
        NEXT_LIT.set(litMachine);
    }

    public ElectricalBlock(Properties properties, String machineId, dev.hector.electricity.engine.Tier tier) {
        super(properties);
        this.machineId = machineId;
        this.tier = tier;
        this.litMachine = NEXT_LIT.get();
        NEXT_LIT.set(false);
        if (litMachine) {
            registerDefaultState(stateDefinition.any().setValue(LIT, false));
        }
    }

    public String machineId() {
        return machineId;
    }

    public boolean litMachine() {
        return litMachine;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        if (NEXT_LIT.get()) {
            builder.add(LIT);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ElectricalBlockEntity(pos, state);
    }

    /** Hoppers look here for the slots. Null means that this block has none. */
    @Override
    public @Nullable WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ElectricalBlockEntity electrical ? electrical.items() : null;
    }

    private boolean hasSlots() {
        return MachineItems.slotCount(machineId) > 0;
    }

    private void openSlots(ServerPlayer player, MachineItems items) {
        var menuType = ModMenus.MACHINES.get(ModMenus.machineMenu(items.getContainerSize()));
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, opener) -> new MachineMenu(menuType, containerId, inventory, items),
                getName()
        ));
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
            player.getInventory().placeItemBackInInventory(stack.copyWithCount(1), net.minecraft.util.Prediction.SERVER_ONLY);
            player.sendSystemMessage(Component.literal("Requires Electricity level " + tier.requiredLevel()));
            return;
        }
        ElectricProgress.addOnce(serverLevel, player, 4, "place:" + machineId);
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
            CableBlock.refreshAt(level, pos.relative(direction));
        }
        if (Multiblocks.isController(machineId)) {
            Multiblocks.refresh(level, pos, machineId, player);
            player.sendSystemMessage(Component.literal(Multiblocks.inspect(level, pos, machineId)));
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.values()) {
            CableBlock.refreshAt(level, pos.relative(direction));
        }
        if (Multiblocks.isController(machineId)) {
            Multiblocks.setPartsLit(level, pos, machineId, false);
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return machineId.equals("sensor");
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return isSignalSource(state) && level.getBlockEntity(pos) instanceof ElectricalBlockEntity sensor ? sensor.signal() : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (litMachine && state.getValue(LIT)) {
            GeneratorEffects.animate(level, pos, machineId, random, true);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            if (hasSlots()) {
                ClientAccess.useMachine(pos);
            } else if (Multiblocks.isGenerator(machineId)) {
                ClientAccess.openMachine(pos);
            }
            return InteractionResult.SUCCESS;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof ElectricalBlockEntity electrical) {
            if (machineId.equals("hand_crank_generator")) {
                electrical.addFuel(80);
                level.playSound(null, pos, dev.hector.electricity.registry.ModSounds.HAND_CRANK, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.0f);
            }
            if (Protection.canOpen(machineId) && (electrical.isOpen() ? !Protection.isFuse(machineId) : machineId.equals("knife_switch"))) {
                electrical.setOpen(!electrical.isOpen());
            }
            if (Multiblocks.isController(machineId)) {
                Multiblocks.refresh(level, pos, machineId, player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
                player.sendSystemMessage(Component.literal(Multiblocks.inspect(level, pos, machineId)));
            }
            if (electrical.items() != null && player instanceof ServerPlayer serverPlayer) {
                openSlots(serverPlayer, electrical.items());
                return InteractionResult.SUCCESS;
            }
            player.sendSystemMessage(Component.literal(electrical.statusLine()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hitResult) {
        if (stack.is(item -> item.is(ModContent.id("engineers_hammer"))) && dev.hector.electricity.engine.Taps.hasTaps(machineId)) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ElectricalBlockEntity electrical) {
                player.sendSystemMessage(Component.literal(getName().getString() + " set to " + electrical.cycleTap() + "."));
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(item -> item.is(ModContent.id("engineers_hammer"))) && Multiblocks.isController(machineId)) {
            if (!level.isClientSide()) {
                Multiblocks.refresh(level, pos, machineId, player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
                player.sendSystemMessage(Component.literal(Multiblocks.inspect(level, pos, machineId)));
            }
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide()) {
            if (hasSlots()) {
                ClientAccess.useMachine(pos);
            }
            return InteractionResult.SUCCESS;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof ElectricalBlockEntity electrical && useSpecialItem(electrical, player, stack)) {
            return InteractionResult.SUCCESS;
        }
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

    /** Tools and parts that act on one kind of machine. Returns true when the item was used. */
    private boolean useSpecialItem(ElectricalBlockEntity electrical, Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(item -> item.is(ModContent.id("multimeter")))) {
            // Read the block without also throwing a switch or turning a crank.
            player.sendSystemMessage(Component.literal("Multimeter: " + electrical.statusLine()));
            return true;
        }
        if (stack.is(item -> item.is(ModContent.id("portable_battery")))) {
            return electrical.usePortableBattery(player, stack);
        }
        if (stack.is(item -> item.is(ModContent.id("voltaite_plate"))) && electrical.renewCell(player)) {
            useOne(player, stack);
            return true;
        }
        if (Protection.isFuse(machineId) && electrical.isOpen() && stack.is(item -> item.is(ModContent.id("copper_wire")))) {
            electrical.setOpen(false);
            useOne(player, stack);
            player.sendSystemMessage(Component.literal("Repaired the fuse."));
            return true;
        }
        return machineId.equals("electric_furnace") && electrical.smelt(player, stack);
    }

    private static void useOne(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }
}
