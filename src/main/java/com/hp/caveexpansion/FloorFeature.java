package com.hp.caveexpansion;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import static com.hp.caveexpansion.Caveexpansion.*;

/** 只在洞室的地表规划地物，整片空间通过检查后再落方块。 */
abstract class FloorFeature extends Feature<NoneFeatureConfiguration> {
    FloorFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public final boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos column = context.origin();
        if (!level.getBiome(column.atY(-12)).is(FOREST)) return false;
        BlockPos ground = findGround(level,column,-16,ForestTerrain.WATER_LINE);
        if (ground == null) return false;
        return grow(level,ground,context.random());
    }

    abstract boolean grow(WorldGenLevel level, BlockPos ground, RandomSource random);

    static BlockPos findGround(WorldGenLevel level, BlockPos column, int high, int low) {
        BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
        for (int y = high; y >= low; y--) {
            probe.set(column.getX(),y,column.getZ());
            if (soil(level.getBlockState(probe))) return column.atY(y);
        }
        return null;
    }

    static boolean soil(BlockState state) {
        return state.is(HUMUS.get()) || state.is(Blocks.MOSS_BLOCK);
    }

    // 沿木纹延续前一格，四分之一的概率重选。每格仍只取一次随机数，完好原木的期望占比保持四分之一。
    static BlockState nextLog(RandomSource random, BlockState previous, BlockState bark, BlockState rotten) {
        int roll = random.nextInt(16);
        if (previous != null && roll >= 4) return previous;
        return roll % 4 == 0 ? bark : rotten;
    }

    static boolean soft(BlockState state) {
        return state.isAir() || state.is(BANK.get()) || state.is(MOONBELL.get()) || state.is(FERN.get())
                || state.is(Blocks.MOSS_CARPET) || state.is(LITTER.get());
    }

    // 每次生成独立持有计划，不能把可变状态留在注册的地物单例上。
    static final class Plan {
        private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();

        void add(BlockPos pos, Block block) {
            add(pos, block.defaultBlockState());
        }

        void add(BlockPos pos, BlockState state) {
            blocks.put(pos,state);
        }

        boolean place(WorldGenLevel level) {
            var it = blocks.entrySet().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                var pos = entry.getKey();
                if (!level.ensureCanWrite(pos)) return false;
                var old = level.getBlockState(pos);
                if (!soft(old)) return false;
                if (old.isAir() && entry.getValue().isAir()) it.remove();
            }
            blocks.forEach((p,state) -> level.setBlock(p,state,Block.UPDATE_CLIENTS));
            return true;
        }
    }
}
