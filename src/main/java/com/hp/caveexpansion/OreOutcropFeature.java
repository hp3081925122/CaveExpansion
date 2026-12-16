package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.common.Tags;

/** 矿脉和地表装饰生成后，把紧贴洞室的矿脉向外平移一格。 */
final class OreOutcropFeature extends Feature<NoneFeatureConfiguration> {
    private static final int FOREST_Y = -12;

    OreOutcropFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        var chunk = level.getChunk(context.origin());
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        // 范围包括水线下和最高岩顶上各一格。相邻群系也会调度地物，先按区段排除。
        int bottom = Math.max(ForestTerrain.WATER_LINE - 1, chunk.getMinBuildHeight());
        int top = Math.min(ForestTerrain.MAX_ROOF + 1, chunk.getMaxBuildHeight() - 1);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean changed = false;
        for (int sy = bottom >> 4; sy <= top >> 4; sy++) {
            var section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
            if (!section.getBiomes().maybeHas(biome -> biome.is(Caveexpansion.FOREST))
                    || !section.maybeHas(OreOutcropFeature::movableOre)) continue;
            int from = Math.max(bottom, sy << 4), to = Math.min(top, (sy << 4) + 15);
            for (int y = from; y <= to; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState ore = section.getBlockState(x, y & 15, z);
                        if (!movableOre(ore)) continue;
                        pos.set(x0 + x, y, z0 + z);
                        changed |= expose(level, pos, ore);
                    }
                }
            }
        }
        return changed;
    }

    private static boolean movableOre(BlockState state) {
        return !state.isAir() && state.is(Tags.Blocks.ORES) && !state.is(StarvineSilver.ORE.get())
                && !state.hasBlockEntity() && state.getFluidState().isEmpty();
    }

    private static boolean expose(WorldGenLevel level, BlockPos pos, BlockState ore) {
        boolean floor = pos.getY() < FOREST_Y;
        Direction outward = floor ? Direction.UP : Direction.DOWN;
        BlockPos surface = pos.relative(outward);
        BlockState cover = level.getBlockState(surface);
        if (floor ? !FloorFeature.soil(cover) : !cover.is(Blocks.DEEPSLATE)) return false;
        if (!level.getBlockState(surface.relative(outward)).isAir()
                || !level.getBiome(surface).is(Caveexpansion.FOREST)
                || !level.getBiome(pos.atY(FOREST_Y)).is(Caveexpansion.FOREST)) return false;

        // 同列连续的矿石只移动最里端，挖开露头仍能顺着矿脉往里挖。
        Direction inward = outward.getOpposite();
        BlockPos end = pos, next = pos.relative(inward);
        while (level.getBlockState(next) == ore) {
            end = next;
            next = end.relative(inward);
        }
        if (!level.getBiome(end).is(Caveexpansion.FOREST)
                || !level.ensureCanWrite(surface) || !level.ensureCanWrite(end)) return false;
        if (!level.setBlock(end, Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS)) return false;
        if (level.setBlock(surface, ore, Block.UPDATE_CLIENTS)) return true;
        level.setBlock(end, ore, Block.UPDATE_CLIENTS);
        return false;
    }
}
