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
    private static final Direction[] SIDES = Direction.values();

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
            var start = roof.above(2 + random.nextInt(7));
            boolean exposed = random.nextInt(24) == 0;
            if (exposed) start = roof;
            if (!placeOre(level, start, exposed)) return false;
            int size = 1 + random.nextInt(3);
            int placed = 1;
            int offset = random.nextInt(SIDES.length);
            for (int i = 0; i < SIDES.length && placed < size; i++) {
                var next = start.relative(SIDES[(i + offset) % SIDES.length]);
                if (next.getY() >= y + 2 && next.getY() <= y + 8 && placeOre(level, next, false)) placed++;
            }
            if (exposed) level.scheduleTick(start, AetherAmber.ORE.get(), 5);
            return true;
        }
        return false;
    }

    private static boolean placeOre(WorldGenLevel level, BlockPos pos, boolean exposed) {
        if (!level.ensureCanWrite(pos) || !level.getBlockState(pos).is(BlockTags.BASE_STONE_OVERWORLD)) return false;
        if (!exposed) {
            for (var side : SIDES) {
                if (!level.getBlockState(pos.relative(side)).isCollisionShapeFullBlock(level, pos.relative(side))) return false;
            }
        }
        return level.setBlock(pos, AetherAmber.ORE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
