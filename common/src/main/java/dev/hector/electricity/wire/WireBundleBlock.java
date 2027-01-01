package dev.hector.electricity.wire;

import dev.hector.electricity.engine.WireLanes;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * One block space that holds up to four separate wires. Each wire is placed with its own item and removed on its
 * own with wire cutters, or by sneaking and right-clicking it with an empty hand. Breaking the block drops them all.
 */
public class WireBundleBlock extends Block implements EntityBlock {
    public WireBundleBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WireBundleBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!(level.getBlockEntity(pos) instanceof WireBundleBlockEntity bundle)) {
            return Block.box(6, 6, 6, 10, 10, 10);
        }
        VoxelShape shape = Shapes.empty();
        for (int lane : bundle.lanes().starts()) {
            for (double[] box : boxes(level, pos, bundle, lane)) {
                shape = Shapes.or(shape, Block.box(box[0], box[1], box[2], box[3], box[4], box[5]));
            }
        }
        if (shape.isEmpty()) {
            return Block.box(6, 6, 6, 10, 10, 10);
        }
        // Aiming between two thin lanes still hits the bundle, not the block behind it.
        return Shapes.or(shape, Shapes.create(shape.bounds()));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    static List<double[]> boxes(BlockGetter level, BlockPos pos, WireBundleBlockEntity bundle, int lane) {
        return bundleBoxes(level, pos, bundle).getOrDefault(lane, List.of());
    }

    /** Every lane's boxes, with hops where wires would pass through each other. The renderer uses the same boxes. */
    public static java.util.Map<Integer, List<double[]>> bundleBoxes(BlockGetter level, BlockPos pos, WireBundleBlockEntity bundle) {
        java.util.Map<Integer, WireLanes.Wire> wires = new java.util.TreeMap<>();
        java.util.Map<Integer, boolean[]> drawn = new java.util.TreeMap<>();
        for (int lane : bundle.lanes().starts()) {
            WireLanes.Wire wire = bundle.wireAt(lane);
            wires.put(lane, wire);
            drawn.put(lane, WireGeometry.drawnSides(Wiring.linkedSides(level, pos, lane, wire.conductor()), bundle.axis()));
        }
        return WireGeometry.bundle(wires, drawn);
    }

    /** The lane of the wire under the player's crosshair, or -1. */
    public static int aimedLane(BlockGetter level, BlockPos pos, Vec3 hit) {
        if (!(level.getBlockEntity(pos) instanceof WireBundleBlockEntity bundle)) {
            return -1;
        }
        Vec3 local = hit.subtract(pos.getX(), pos.getY(), pos.getZ());
        return WireGeometry.laneAt(local, bundle.lanes().starts(), lane -> boxes(level, pos, bundle, lane));
    }

    /** Takes out one wire and gives it to the player. Removes the block with the last one. */
    public static boolean cut(Level level, BlockPos pos, Player player, Vec3 hit) {
        if (!(level.getBlockEntity(pos) instanceof WireBundleBlockEntity bundle)) {
            return false;
        }
        int lane = aimedLane(level, pos, hit);
        WireLanes.Wire removed = lane < 0 ? null : bundle.remove(lane);
        if (removed == null) {
            return false;
        }
        Item item = ModContent.ITEMS.get(WireIds.id(removed));
        if (item != null && !player.getAbilities().instabuild) {
            player.getInventory().placeItemBackInInventory(new ItemStack(item), net.minecraft.util.Prediction.SERVER_ONLY);
        }
        level.playSound(null, pos, dev.hector.electricity.registry.ModSounds.SPARK, net.minecraft.sounds.SoundSource.BLOCKS, 0.3f, 0.8f);
        if (bundle.lanes().isEmpty()) {
            level.removeBlock(pos, false);
        }
        return true;
    }

    public static String describe(WireBundleBlockEntity bundle) {
        WireLanes lanes = bundle.lanes();
        if (lanes.isEmpty()) {
            return "Empty wire space";
        }
        StringBuilder text = new StringBuilder("Wires: ");
        boolean first = true;
        for (int lane : lanes.starts()) {
            WireLanes.Wire wire = lanes.at(lane);
            if (!first) {
                text.append(", ");
            }
            first = false;
            text.append(wire.conductor().title()).append(" (").append(wire.gauge().title().toLowerCase()).append(", ")
                    .append(wire.gauge().ratingText()).append(')');
        }
        return text.toString();
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.getItem() instanceof WireItem) {
            // The wire item adds itself to this block.
            return InteractionResult.PASS;
        }
        if (stack.is(item -> item.is(ModContent.id("wire_cutters")))) {
            if (!level.isClientSide() && cut(level, pos, player, hitResult.getLocation()) && !player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(item -> item.is(ModContent.id("multimeter")))) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof WireBundleBlockEntity bundle) {
                player.sendSystemMessage(Component.literal("Multimeter: " + describe(bundle)));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            cut(level, pos, player, hitResult.getLocation());
        } else if (level.getBlockEntity(pos) instanceof WireBundleBlockEntity bundle) {
            player.sendSystemMessage(Component.literal(describe(bundle) + ". Sneak and right-click, or use wire cutters, to take one out."));
        }
        return InteractionResult.SUCCESS;
    }
}
