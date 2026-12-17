package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import static com.hp.caveexpansion.StarvineSilver.*;

final class StarsilverMotherRock extends AmethystBlock {
    private static final MapCodec<StarsilverMotherRock> CODEC = simpleCodec(StarsilverMotherRock::new);
    private static final Direction[] SIDES = Direction.values();

    StarsilverMotherRock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<StarsilverMotherRock> codec() {
        return CODEC;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(BuddingAmethystBlock.GROWTH_CHANCE) != 0) return;
        Direction side = SIDES[random.nextInt(SIDES.length)];
        BlockPos target = pos.relative(side);
        BlockState current = level.getBlockState(target);
        AmethystClusterBlock next;
        if (BuddingAmethystBlock.canClusterGrowAtState(current)) {
            next = SMALL_BUD.get();
        } else {
            // 相邻母岩只推进朝外生长、根部贴在自己这一面的晶芽。
            if (current.is(SMALL_BUD.get())) next = MEDIUM_BUD.get();
            else if (current.is(MEDIUM_BUD.get())) next = LARGE_BUD.get();
            else if (current.is(LARGE_BUD.get())) next = CLUSTER.get();
            else return;
            if (current.getValue(AmethystClusterBlock.FACING) != side) return;
        }
        level.setBlockAndUpdate(target, next.defaultBlockState()
                .setValue(AmethystClusterBlock.FACING, side)
                .setValue(AmethystClusterBlock.WATERLOGGED, current.getFluidState().getType() == Fluids.WATER));
    }
}
