package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

final class AmberOreFeature extends Feature<NoneFeatureConfiguration> {
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    private static final int[] STEP_Y = {0, 1, -1};

    AmberOreFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var column = context.origin();
        if (!level.getBiome(column.atY(-12)).is(Caveexpansion.FOREST)) return false;
        // 雕刻生成的连续两层深板岩标记岩顶，下方须有足够净空，避开树干和地基。
        for (int y = ForestTerrain.MAX_ROOF; y >= -6; y--) {
            var roof = column.atY(y);
            if (!level.getBlockState(roof).is(Blocks.DEEPSLATE) || !level.getBlockState(roof.above()).is(Blocks.DEEPSLATE)
                    || !level.isEmptyBlock(roof.below()) || !level.isEmptyBlock(roof.below(2))
                    || !level.isEmptyBlock(roof.below(3))) continue;
            if (!placeExposedOre(level, roof)) return false;
            int size = 1 + random.nextInt(3);
            int placed = 1;
            int offset = random.nextInt(HORIZONTAL.length);
            for (int i = 0; i < HORIZONTAL.length && placed < size; i++) {
                var neighbor = roof.relative(HORIZONTAL[(i + offset) % HORIZONTAL.length]);
                for (int dy : STEP_Y) {
                    if (placeExposedOre(level, neighbor.offset(0, dy, 0))) {
                        placed++;
                        break;
                    }
                }
            }
            // 仅在起始块注册计划刻，其 3 格检测范围已覆盖整簇 1~3 格矿脉；起始块被挖后邻块会经由 neighborChanged 接管。
            level.scheduleTick(roof, AetherAmber.ORE.get(), 5);
            return true;
        }
        return false;
    }

    private static boolean placeExposedOre(WorldGenLevel level, BlockPos pos) {
        var below = pos.below();
        if (!level.ensureCanWrite(pos) || !level.ensureCanWrite(below)) return false;
        if (!level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD) || !level.isEmptyBlock(below)) return false;
        return level.setBlock(pos, AetherAmber.ORE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
