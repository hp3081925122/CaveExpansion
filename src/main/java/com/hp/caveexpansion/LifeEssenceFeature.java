package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class LifeEssenceFeature extends FloorFeature {
    @Override
    boolean grow(WorldGenLevel level, BlockPos ground, RandomSource random) {
        // 一次只放一颗。少数在洞底露头，其余只能替换六面被包住的深板岩。
        boolean surface = random.nextInt(8) == 0 && level.getBlockState(ground.above()).isAir();
        BlockPos pos = surface ? ground : ground.below(1 + random.nextInt(4));
        if (!level.ensureCanWrite(pos) || !level.getBlockState(pos.below()).is(Blocks.DEEPSLATE)) return false;
        if (!surface) {
            if (!level.getBlockState(pos).is(Blocks.DEEPSLATE)) return false;
            for (Direction side : Direction.values()) {
                BlockPos neighbor = pos.relative(side);
                if (!level.getBlockState(neighbor).isCollisionShapeFullBlock(level, neighbor)) return false;
            }
        }
        return level.setBlock(pos, Caveexpansion.LIFE_ORE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
