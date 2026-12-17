package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

final class SilkRopeBlock extends Block implements SimpleWaterloggedBlock {
    private static final VoxelShape OUTLINE = Block.box(5.5, 0, 5.5, 10.5, 16, 10.5);
    private static final VoxelShape STRAND = Block.box(7, 0, 7, 9, 16, 9);

    private static final MapCodec<SilkRopeBlock> CODEC = simpleCodec(SilkRopeBlock::new);

    @Override
    protected MapCodec<SilkRopeBlock> codec() {
        return CODEC;
    }

    SilkRopeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(pos).is(Fluids.WATER));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState support = level.getBlockState(above);
        return support.is(this) || support.is(BlockTags.LEAVES) || support.is(Caveexpansion.LEAVES.get())
                || Block.canSupportCenter(level, above, Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction side, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        if (side == Direction.UP && !canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return state;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    // 碰撞细于选框，玩家可以进入绳子所在格，再靠水平碰撞触发原版爬梯。
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return STRAND;
    }

    static final class RopeItem extends BlockItem {
        RopeItem(Block rope, Properties properties) {
            super(rope, properties);
        }

        @Override
        public InteractionResult place(BlockPlaceContext context) {
            var level = context.getLevel();
            BlockPos clicked = context.getClickedPos();
            if (!context.replacingClickedOnBlock()) clicked = clicked.relative(context.getClickedFace().getOpposite());
            if (!level.getBlockState(clicked).is(getBlock())) return super.place(context);

            // 在同一列寻找绳尾，仍由原版放置流程校验碰撞、触发放置事件并扣除物品。
            BlockPos tip = clicked.below();
            while (level.isInWorldBounds(tip) && level.getBlockState(tip).is(getBlock())) tip = tip.below();
            if (!level.isInWorldBounds(tip) || !level.getWorldBorder().isWithinBounds(tip)
                    || !level.isEmptyBlock(tip)) return InteractionResult.FAIL;
            var player = context.getPlayer();
            if (player != null && (!level.mayInteract(player, tip)
                    || !player.mayUseItemAt(tip, Direction.DOWN, context.getItemInHand()))) return InteractionResult.FAIL;
            return super.place(BlockPlaceContext.at(context, tip, Direction.DOWN));
        }
    }
}
