package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

import static com.hp.caveexpansion.Caveexpansion.*;

final class HollowLogFeature extends FloorFeature {
    private static final ResourceKey<LootTable> CACHE = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(MOD_ID,"chests/hollow_log"));

    @Override
    boolean grow(WorldGenLevel level, BlockPos ground, RandomSource random) {
        boolean east = random.nextBoolean();
        Direction.Axis axis = east ? Direction.Axis.X : Direction.Axis.Z;
        BlockState bark = LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS,axis);
        BlockState rotten = DECAYED.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS,axis);
        int length = 6 + random.nextInt(5);
        Plan plan = new Plan();
        // 七列横截面分别记录同一高度的上一段木纹，断口与采光窗处断开。
        BlockState[][] grain = new BlockState[7][7];
        BlockPos cache = null;
        int previous = ground.getY();
        BlockPos[] walkway = new BlockPos[length*2 + 5];
        for (int i = -length; i <= length; i++) {
            BlockPos middle = ground.offset(east ? i : 0,0,east ? 0 : i);
            BlockPos path = findGround(level,middle,previous+2,previous-2);
            if (path == null || path.getY() < ForestTerrain.WATER_LINE) return false;
            if (i != -length && Math.abs(path.getY()-previous) > 1) return false;
            previous = path.getY();
            walkway[length+2+i] = path.above();
            int end = length - Math.abs(i);
            for (int j = -3; j <= 3; j++) {
                int side = Math.abs(j);
                BlockPos base = path.offset(east ? 0 : j,0,east ? j : 0);
                BlockPos soil = findGround(level,base,base.getY()+2,base.getY()-2);
                if (soil == null || soil.getY() > base.getY()+1 && side <= 1) return false;
                // 横截面中部保留三格宽的通道，两端破碎，侧面各有一处采光缺口。
                int top = side <= 1 ? 6 : side == 2 ? 5 : 4;
                int bottom = side <= 1 ? 1 : side == 2 ? 2 : 3;
                boolean opening = (j > 0 && i >= -4 && i <= -3) || (j < 0 && i >= 2 && i <= 3);
                int from = Math.max(1,soil.getY()-base.getY()+1);
                for (int y = from; y <= top; y++) {
                    BlockPos block = base.above(y);
                    boolean empty = y > bottom && y < top - (side == 1 || side == 2 ? 1 : 0);
                    if (side == 3 && opening && y >= 2) empty = true;
                    if (side >= 2 && end == 0 && y > 1) empty = true;
                    if (empty) {
                        grain[j+3][y] = null;
                        plan.add(block,Blocks.CAVE_AIR);
                    } else if (side == 1 && y == top-1 && i % 4 == 0) {
                        grain[j+3][y] = null;
                        plan.add(block,GILLS.get());
                    } else if (end < 2) {
                        plan.add(block,rotten);
                    } else {
                        grain[j+3][y] = nextLog(random, grain[j+3][y], bark, rotten);
                        plan.add(block,grain[j+3][y]);
                    }
                }
                if (side <= 1 && soil.getY() < base.getY()) {
                    for (int y = soil.getY()+1; y <= base.getY(); y++) plan.add(base.atY(y),rotten);
                }
                if (side < 3 && end > 0 && random.nextInt(4) == 0) plan.add(base.above(top+1),Blocks.MOSS_CARPET);
                if (side == 1 && j > 0 && i == 0) {
                    cache = base.above(2);
                    plan.add(cache,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.UP));
                }
            }
        }
        // 通道顺坡起伏。两端向外延两格，用暮青木阶补齐一格落差，自动跳跃关闭时也能走通。
        Direction forward = east ? Direction.EAST : Direction.SOUTH;
        for (int sign : new int[]{-1,1}) {
            int edge = length+2+sign*length;
            Direction outside = sign > 0 ? forward : forward.getOpposite();
            for (int n = 1; n <= 2; n++) {
                int idx = edge + n*sign;
                BlockPos last = walkway[idx-sign];
                BlockPos next = findGround(level,last.relative(outside),last.getY()+1,last.getY()-3);
                if (next == null || next.getY() < ForestTerrain.WATER_LINE) return false;
                if (n == 2 && last.getY()-next.getY() > 1) return false;
                while (last.getY()-next.getY() > 1) {
                    next = next.above();
                    plan.add(next,rotten);
                }
                walkway[idx] = next;
            }
        }
        for (int i = 0; i < walkway.length; i++) {
            int y = walkway[i].getY();
            boolean back = i > 0 && walkway[i-1].getY() > y;
            boolean ahead = i+1 < walkway.length && walkway[i+1].getY() > y;
            if (back && ahead) {
                plan.add(walkway[i].above(),GLOAM_SLAB.get());
            } else if (back || ahead) {
                plan.add(walkway[i].above(),GLOAM_STAIRS.get().defaultBlockState()
                        .setValue(StairBlock.FACING,ahead ? forward : forward.getOpposite()));
            } else {
                plan.add(walkway[i].above(),Blocks.CAVE_AIR);
            }
            plan.add(walkway[i].above(2),Blocks.CAVE_AIR);
        }
        if (cache == null || !plan.place(level)) return false;
        RandomizableContainer.setBlockEntityLootTable(level,random,cache,CACHE);
        return true;
    }
}
