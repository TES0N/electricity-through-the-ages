package dev.hector.electricity.wire;

import dev.hector.electricity.engine.WireLanes;
import dev.hector.electricity.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Holds the separate wires that share one block. */
public class WireBundleBlockEntity extends BlockEntity {
    private WireLanes lanes = new WireLanes();
    private Direction.Axis axis = Direction.Axis.Z;

    public WireBundleBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.WIRE_ENTITY, pos, state);
    }

    /** A copy. Change the wires with {@link #place} and {@link #remove}. */
    public WireLanes lanes() {
        return lanes.copy();
    }

    public WireLanes.Wire wireAt(int lane) {
        return lanes.at(lane);
    }

    public Direction.Axis axis() {
        return axis;
    }

    public void setAxis(Direction.Axis newAxis) {
        axis = newAxis;
        changed();
    }

    public boolean place(int lane, WireLanes.Wire wire) {
        boolean placed = lanes.place(lane, wire);
        if (placed) {
            changed();
        }
        return placed;
    }

    public WireLanes.Wire remove(int lane) {
        WireLanes.Wire removed = lanes.remove(lane);
        if (removed != null) {
            changed();
        }
        return removed;
    }

    /** For tests and world conversion: replaces every wire at once. */
    public void setLanes(WireLanes newLanes) {
        lanes = newLanes.copy();
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("wires", lanes.encode());
        output.putString("axis", axis.getSerializedName());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        lanes = WireLanes.decode(input.getIntOr("wires", 0));
        String name = input.getString("axis").orElse("z");
        axis = Direction.Axis.byName(name) == null ? Direction.Axis.Z : Direction.Axis.byName(name);
    }

    /** Breaking the block gives back every wire in it. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null || level.isClientSide()) {
            return;
        }
        for (int lane : lanes.starts()) {
            Item item = ModContent.ITEMS.get(WireIds.id(lanes.at(lane)));
            if (item != null) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(item));
            }
        }
        lanes = new WireLanes();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
