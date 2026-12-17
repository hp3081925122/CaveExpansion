package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.UP;

final class StarfruitGarlandBlock extends CrossCollisionBlock {
    private static final VoxelShape[] OUTLINES = buildOutlines();

    private static final MapCodec<StarfruitGarlandBlock> CODEC = simpleCodec(StarfruitGarlandBlock::new);

    @Override
    protected MapCodec<StarfruitGarlandBlock> codec() {
        return CODEC;
    }

    StarfruitGarlandBlock(Properties properties) {
        super(6, 14, 2, 14, 14, properties);
        registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false)
                .setValue(SOUTH, false).setValue(WEST, false).setValue(UP, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, WATERLOGGED);
    }

    private boolean connects(BlockState neighbor, BlockGetter level, BlockPos pos, Direction side) {
        return neighbor.is(this) || neighbor.is(Caveexpansion.SILK_ROPE.get()) || neighbor.is(Blocks.IRON_CHAIN)
                || neighbor.is(BlockTags.FENCES) || neighbor.is(BlockTags.WALLS)
                || neighbor.isFaceSturdy(level, pos, side.getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        var level = context.getLevel();
        BlockState state = defaultBlockState().setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
        for (var entry : PROPERTY_BY_DIRECTION.entrySet()) {
            BlockPos adjacent = pos.relative(entry.getKey());
            state = state.setValue(entry.getValue(), connects(level.getBlockState(adjacent), level, adjacent, entry.getKey()));
        }
        return state.setValue(UP, Block.canSupportCenter(level, pos.above(), Direction.DOWN));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (side == Direction.UP) return state.setValue(UP, Block.canSupportCenter(level, neighborPos, Direction.DOWN));
        return side.getAxis().isHorizontal()
                ? state.setValue(PROPERTY_BY_DIRECTION.get(side), connects(neighbor, level, neighborPos, side)) : state;
    }

    // 只让灯果、灯结和实际存在的绳臂进入选框，走过串灯时不阻挡玩家。
    private static VoxelShape[] buildOutlines() {
        VoxelShape[] shapes = new VoxelShape[16];
        VoxelShape fruit = Shapes.or(Block.box(5, 2, 5, 11, 10, 11), Block.box(6.5, 10, 6.5, 9.5, 16, 9.5));
        VoxelShape[] arms = {Block.box(7, 12, 0, 9, 14, 8), Block.box(8, 12, 7, 16, 14, 9),
                Block.box(7, 12, 8, 9, 14, 16), Block.box(0, 12, 7, 8, 14, 9)};
        for (int mask = 0; mask < shapes.length; mask++) {
            VoxelShape shape = fruit;
            for (int i = 0; i < arms.length; i++) {
                if ((mask & (1 << i)) != 0) shape = Shapes.or(shape, arms[i]);
            }
            shapes[mask] = shape;
        }
        return shapes;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINES[(state.getValue(NORTH) ? 1 : 0) | (state.getValue(EAST) ? 2 : 0)
                | (state.getValue(SOUTH) ? 4 : 0) | (state.getValue(WEST) ? 8 : 0)];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }
}
