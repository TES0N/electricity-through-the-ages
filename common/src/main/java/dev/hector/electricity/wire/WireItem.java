package dev.hector.electricity.wire;

import dev.hector.electricity.engine.Conductor;
import dev.hector.electricity.engine.WireGauge;
import dev.hector.electricity.engine.WireLanes;
import dev.hector.electricity.progress.ElectricProgress;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Consumer;

/** One separate conductor. Several fit in one block, side by side. */
public class WireItem extends Item {
    private final Conductor conductor;
    private final WireGauge gauge;

    public WireItem(Properties properties, Conductor conductor, WireGauge gauge) {
        super(properties);
        this.conductor = conductor;
        this.gauge = gauge;
    }

    public Conductor conductor() {
        return conductor;
    }

    public WireGauge gauge() {
        return gauge;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        WireLanes.Wire wire = new WireLanes.Wire(conductor, gauge);
        BlockPos target;
        if (level.getBlockEntity(clicked) instanceof WireBundleBlockEntity bundle && bundle.lanes().choose(gauge, -1) >= 0) {
            target = clicked;
        } else {
            target = clicked.relative(face);
            BlockState there = level.getBlockState(target);
            if (!(there.getBlock() instanceof WireBundleBlock) && !there.canBeReplaced(new BlockPlaceContext(context))) {
                return InteractionResult.FAIL;
            }
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && !ElectricProgress.canUse(serverPlayer, gauge.tier())) {
            player.sendSystemMessage(Component.literal("Requires Electricity level " + gauge.tier().requiredLevel()));
            return InteractionResult.FAIL;
        }
        Direction toward = target.equals(clicked) ? null : face.getOpposite();
        boolean fresh = !(level.getBlockEntity(target) instanceof WireBundleBlockEntity);
        WireLanes here = fresh ? new WireLanes() : ((WireBundleBlockEntity) level.getBlockEntity(target)).lanes();
        int lane = Wiring.preferredLane(level, target, here, wire, toward);
        if (lane < 0) {
            if (player != null) {
                player.sendSystemMessage(Component.literal("No room here. A block holds four low-voltage wires, two medium-voltage wires, or one high-voltage wire."));
            }
            return InteractionResult.FAIL;
        }
        Block block = ModContent.BLOCKS.get(WireIds.BUNDLE);
        if (fresh) {
            level.setBlock(target, block.defaultBlockState(), Block.UPDATE_ALL);
        }
        if (!(level.getBlockEntity(target) instanceof WireBundleBlockEntity bundle)) {
            return InteractionResult.FAIL;
        }
        if (fresh) {
            Direction look = new BlockPlaceContext(context).getNearestLookingDirection();
            bundle.setAxis(look.getAxis());
        }
        if (!bundle.place(lane, wire)) {
            return InteractionResult.FAIL;
        }
        level.playSound(null, target, dev.hector.electricity.registry.ModSounds.SPARK, SoundSource.BLOCKS, 0.25f, 1.6f);
        if (player == null || !player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            ElectricProgress.addOnce(serverLevel, serverPlayer, 2, "wire:" + conductor.id());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(Component.literal(gauge.title() + ", " + gauge.ratingText() + ". " + gauge.perBlock() + " fit in one block."));
        String need = conductor.dc()
                ? "DC machines need both a positive (+) and a negative (-) wire."
                : conductor == Conductor.NEUTRAL
                ? "Single-phase machines need a line and the neutral. Three-phase runs as wye (star) with it, delta without."
                : "Three-phase needs L1, L2, and L3. Single-phase needs a line and the neutral.";
        tooltip.accept(Component.literal(need));
        tooltip.accept(Component.literal("Wire cutters take one wire back out."));
    }
}
