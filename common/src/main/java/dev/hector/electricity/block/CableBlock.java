package dev.hector.electricity.block;

import dev.hector.electricity.cable.CableKind;
import dev.hector.electricity.cable.CablePorts;
import dev.hector.electricity.engine.Tier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.util.RandomSource;

import java.util.Map;

/** A cable that starts as a straight run and opens only the arms that touch a compatible neighbor. */
public class CableBlock extends ElectricalBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
    public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = Map.of(
            Direction.NORTH, NORTH,
            Direction.EAST, EAST,
            Direction.SOUTH, SOUTH,
            Direction.WEST, WEST,
            Direction.UP, UP,
            Direction.DOWN, DOWN
    );

    private final CableKind kind;
    private final boolean legacy;

    public CableBlock(Properties properties, String machineId, Tier tier, CableKind kind, boolean legacy) {
        super(properties, machineId, tier);
        this.kind = kind;
        this.legacy = legacy;
        registerDefaultState(stateDefinition.any()
                .setValue(AXIS, Direction.Axis.Z)
                .setValue(NORTH, false)
                .setValue(EAST, false)
                .setValue(SOUTH, false)
                .setValue(WEST, false)
                .setValue(UP, false)
                .setValue(DOWN, false));
    }

    public CableKind kind() {
        return kind;
    }

    public boolean legacy() {
        return legacy;
    }

    public static boolean connected(BlockState state, Direction direction) {
        BooleanProperty property = PROPERTY_BY_DIRECTION.get(direction);
        return state.hasProperty(property) && state.getValue(property);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AXIS, NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction look = context.getNearestLookingDirection();
        Direction.Axis axis = look.getAxis();
        BlockState state = defaultBlockState().setValue(AXIS, axis);
        return refresh(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            LevelReader level,
            ScheduledTickAccess ticks,
            BlockPos pos,
            Direction direction,
            BlockPos neighborPos,
            BlockState neighborState,
            RandomSource random
    ) {
        return refresh(state, level, pos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this)) {
            refreshAround(level, pos);
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockState(pos).getBlock() instanceof CableBlock) {
            refreshAround(level, pos);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = Block.box(5, 5, 5, 11, 11, 11);
        if (connected(state, Direction.NORTH)) {
            shape = Shapes.or(shape, Block.box(5, 5, 0, 11, 11, 5));
        }
        if (connected(state, Direction.SOUTH)) {
            shape = Shapes.or(shape, Block.box(5, 5, 11, 11, 11, 16));
        }
        if (connected(state, Direction.WEST)) {
            shape = Shapes.or(shape, Block.box(0, 5, 5, 5, 11, 11));
        }
        if (connected(state, Direction.EAST)) {
            shape = Shapes.or(shape, Block.box(11, 5, 5, 16, 11, 11));
        }
        if (connected(state, Direction.DOWN)) {
            shape = Shapes.or(shape, Block.box(5, 0, 5, 11, 5, 11));
        }
        if (connected(state, Direction.UP)) {
            shape = Shapes.or(shape, Block.box(5, 11, 5, 11, 16, 11));
        }
        return shape;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        refreshAround(level, pos);
    }

    public static void refreshAround(Level level, BlockPos pos) {
        refreshAt(level, pos);
        for (Direction direction : Direction.values()) {
            refreshAt(level, pos.relative(direction));
        }
    }

    public static void refreshAt(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CableBlock)) {
            return;
        }
        BlockState updated = refresh(state, level, pos);
        if (updated != state) {
            level.setBlock(pos, updated, 3, 0);
        }
    }

    /**
     * An unconnected cable stays a straight run along its placement axis.
     * One real connection keeps the opposite end, so a run still reads as a line.
     * Two or more connections show only those arms, which makes corners and T-junctions.
     */
    private static BlockState refresh(BlockState state, LevelReader level, BlockPos pos) {
        Direction[] directions = Direction.values();
        boolean[] linked = new boolean[directions.length];
        int links = 0;
        Direction only = null;
        for (Direction direction : directions) {
            boolean link = canConnect(level, pos, direction);
            linked[direction.ordinal()] = link;
            if (link) {
                links++;
                only = direction;
            }
        }
        BlockState updated = state;
        Direction.Axis axis = state.getValue(AXIS);
        for (Direction direction : directions) {
            boolean open;
            if (links == 0) {
                open = direction.getAxis() == axis;
            } else if (links == 1) {
                open = linked[direction.ordinal()] || direction == only.getOpposite();
            } else {
                open = linked[direction.ordinal()];
            }
            updated = updated.setValue(PROPERTY_BY_DIRECTION.get(direction), open);
        }
        return updated;
    }

    private static boolean canConnect(LevelReader level, BlockPos pos, Direction direction) {
        BlockState self = level.getBlockState(pos);
        BlockState neighbor = level.getBlockState(pos.relative(direction));
        return CablePorts.compatible(self, neighbor);
    }

}
