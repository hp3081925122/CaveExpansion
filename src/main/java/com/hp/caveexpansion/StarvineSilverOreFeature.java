package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class StarvineSilverOreFeature extends FloorFeature {
    @Override
    boolean grow(WorldGenLevel level, BlockPos ground, RandomSource random) {
        // 地表只留一块露头，不掀开植被、半砖坡或树根。其余沿坡下的深板岩延伸。
        if (!level.getBlockState(ground.above()).isAir()
                || !level.getBlockState(ground.below()).is(Blocks.DEEPSLATE)) return false;
        var ore = StarvineSilver.ORE.get().defaultBlockState();
        level.setBlock(ground, ore, Block.UPDATE_CLIENTS);
        BlockPos core = ground.below();
        level.setBlock(core, ore, Block.UPDATE_CLIENTS);
        int branches = 1 + random.nextInt(3);
        for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            BlockPos next = core.relative(side);
            if (!level.ensureCanWrite(next) || !level.getBlockState(next).is(Blocks.DEEPSLATE)) continue;
            level.setBlock(next, ore, Block.UPDATE_CLIENTS);
            if (random.nextBoolean() && level.getBlockState(next.below()).is(Blocks.DEEPSLATE)) {
                level.setBlock(next.below(), ore, Block.UPDATE_CLIENTS);
            }
            if (--branches == 0) break;
        }
        return true;
    }
}
