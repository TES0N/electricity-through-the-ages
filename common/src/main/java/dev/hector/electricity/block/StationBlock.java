package dev.hector.electricity.block;

import dev.hector.electricity.engine.Tier;
import dev.hector.electricity.menu.StationMenu;
import dev.hector.electricity.progress.ElectricProgress;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class StationBlock extends Block {
    private final String stationName;
    private final String blockId;
    private final Tier tier;

    public StationBlock(Properties properties, String blockId, String stationName, Tier tier) {
        super(properties);
        this.blockId = blockId;
        this.stationName = stationName;
        this.tier = tier;
    }

    public String stationName() {
        return stationName;
    }

    public String blockId() {
        return blockId;
    }

    public Tier tier() {
        return tier;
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
        ElectricProgress.addOnce(serverLevel, player, 6, "place:" + stationName);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (!ElectricProgress.canUse(serverPlayer, tier)) {
            serverPlayer.sendSystemMessage(Component.literal("Requires Electricity level " + tier.requiredLevel()));
            return InteractionResult.SUCCESS;
        }
        var menuType = ModMenus.MENUS.get(blockId);
        if (menuType == null) {
            return InteractionResult.SUCCESS;
        }
        serverPlayer.openMenu(new SimpleMenuProvider(
                (containerId, inventory, opener) -> new StationMenu(
                        menuType,
                        containerId,
                        inventory,
                        stationName,
                        tier,
                        blockId,
                        ContainerLevelAccess.create(level, pos)
                ),
                Component.literal(stationName)
        ));
        return InteractionResult.SUCCESS;
    }
}
