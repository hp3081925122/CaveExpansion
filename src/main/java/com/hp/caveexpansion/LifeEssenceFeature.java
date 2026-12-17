package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import static com.hp.caveexpansion.Caveexpansion.*;

final class LifeEssenceFeature extends Feature<NoneFeatureConfiguration> {
    LifeEssenceFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        BlockPos origin = context.origin();
        var tree = new ForestTerrain(level.getSeed()).tree(origin.getX() >> 5, origin.getZ() >> 5);
        // 一个树心只归一个区块。树根跨界时也只抽一次，且不改写相邻区块。
        if ((tree.x() >> 4) != (origin.getX() >> 4) || (tree.z() >> 4) != (origin.getZ() >> 4)) return false;
        BlockPos trunk = new BlockPos(tree.x(), -12, tree.z());
        if (!level.getBiome(trunk).is(FOREST)) return false;
        for (int y = ForestTerrain.MAX_ROOF; y >= tree.base() + 14; y--) {
            BlockPos root = trunk.atY(y);
            if (!level.getBlockState(root).is(Blocks.DEEPSLATE) || !level.getBlockState(root.below()).is(LOG.get())) continue;
            for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(context.random())) {
                for (int r = 4; r <= 7; r++) {
                    BlockPos column = root.relative(side, r);
                    if ((column.getX() >> 4) != (tree.x() >> 4) || (column.getZ() >> 4) != (tree.z() >> 4)) break;
                    for (int dy = -4; dy <= 4; dy++) {
                        BlockPos pos = column.offset(0, dy, 0);
                        if (!level.getBlockState(pos).is(Blocks.DEEPSLATE)
                                || !level.getBlockState(pos.below()).is(LOG.get())
                                || !level.getBlockState(pos.below(2)).is(LOG.get())
                                || !level.ensureCanWrite(pos)) continue;
                        if (!level.setBlock(pos, LIFE_ORE.get().defaultBlockState(), Block.UPDATE_CLIENTS)) return false;
                        // 只有生成时与原树绑定的矿石能触发断裂，贯通洞底的螺旋木阶树保留。
                        if (!tree.rooted()) LifeEssenceOre.bindRoot(level, pos, root);
                        return true;
                    }
                }
            }
            break;
        }
        return false;
    }
}
