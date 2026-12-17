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
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

import static com.hp.caveexpansion.Caveexpansion.*;

final class GloamStumpFeature extends FloorFeature {
    private static final ResourceKey<LootTable> CACHE = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(MOD_ID,"chests/gloam_stump"));

    @Override
    boolean grow(WorldGenLevel level, BlockPos ground, RandomSource random) {
        // 先在坡面找出树心地板高度，树心空间为七格见方，外侧树皮和板根顺坡扎入地面。
        BlockPos[][] soil = new BlockPos[15][15];
        int deck = ground.getY()+1;
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                int r2 = x*x+z*z;
                if (r2 > 49) continue;
                BlockPos base = findGround(level,ground.offset(x,0,z),ground.getY()+4,ground.getY()-4);
                if (base == null || base.getY() < ForestTerrain.WATER_LINE) return false;
                soil[x+7][z+7] = base;
                if (Math.max(Math.abs(x),Math.abs(z)) <= 3) deck = Math.max(deck,base.getY()+1);
            }
        }

        Direction front = Direction.from2DDataValue(random.nextInt(4));
        for (int i = 0; i < 4; i++) {
            BlockPos outside = ground.relative(front,7);
            int approach = soil[outside.getX()-ground.getX()+7][outside.getZ()-ground.getZ()+7].getY();
            if (approach <= deck && deck-approach <= 3) break;
            if (i == 3) return false;
            front = front.getClockWise();
        }
        Frame frame = new Frame(ground.atY(deck),front,front.getClockWise());
        Plan plan = new Plan();
        BlockState bark = LOG.get().defaultBlockState();
        BlockState rotten = DECAYED.get().defaultBlockState();
        double phase = random.nextDouble()*Math.PI*2;
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                if (x*x+z*z > 49) continue;
                BlockPos col = frame.at(x,0,z);
                BlockPos base = soil[col.getX()-ground.getX()+7][col.getZ()-ground.getZ()+7];
                double angle = Math.atan2(z,x)+phase;
                double radius = Math.hypot(x,z);
                boolean inside = Math.max(Math.abs(x),Math.abs(z)) <= 3;
                boolean entry = z > 3 && Math.abs(x) <= 1;
                boolean wall = radius <= 5.55 + 0.35*Math.sin(angle*5) || Math.abs(x)==4 && Math.abs(z)==4;
                int top;
                if (inside) {
                    top = 0;
                } else if (wall) {
                    top = 11 + (int)Math.round(1.5*Math.sin(3*angle)) + random.nextInt(3);
                    if (z >= 4 && Math.abs(x) <= 2) top = 9;
                } else {
                    top = (int)Math.floor(3.5*Math.cos(6*angle) - (radius-5.5));
                }
                if (entry && z >= 6) continue;
                BlockState grain = null;
                for (int y = base.getY()-deck+1; y <= top; y++) {
                    if (entry && y > 0 && y <= 4) continue;
                    if (y == 0 && inside && x*x+z*z <= 2) plan.add(col,Blocks.MOSS_BLOCK);
                    else if (y == 0 && entry) plan.add(col,GLOAM_PLANKS.get());
                    else {
                        grain = nextLog(random, grain, bark, rotten);
                        plan.add(col.above(y),grain);
                    }
                }
                if (wall && !inside && !entry && random.nextInt(3)==0) plan.add(col.above(top+1),Blocks.MOSS_CARPET);
                if (inside) {
                    // 内部净空也纳入检查，避免树桩包裹已经生成的矿道、菌柄或其他结构。
                    for (int y = 1; y <= 10; y++) plan.add(col.above(y),Blocks.CAVE_AIR);
                }
            }
        }

        // 门洞外侧的过渡阶。过高的地面会在整体验证时拒绝本次选址。
        int previous = deck;
        for (int z = 4; z <= 10; z++) {
            BlockPos col = frame.at(0,0,z);
            BlockPos base = z <= 7 ? soil[col.getX()-ground.getX()+7][col.getZ()-ground.getZ()+7]
                    : findGround(level,col,previous+1,previous-3);
            if (base == null || base.getY() < ForestTerrain.WATER_LINE) return false;
            if (z > 7 && base.getY() >= previous) break;
            int path = z <= 5 ? deck : Math.max(previous-1,base.getY());
            if (base.getY() > path || path > previous || (path != base.getY() && z==10)) return false;
            for (int y = base.getY()+1; y <= path; y++) plan.add(col.atY(y),GLOAM_PLANKS.get());
            plan.add(col.atY(path+1),path < previous
                    ? GLOAM_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING,front.getOpposite())
                    : Blocks.CAVE_AIR.defaultBlockState());
            plan.add(col.atY(path+2),Blocks.CAVE_AIR);
            if (z >= 7 && path == base.getY() && previous == path) break;
            previous = path;
        }

        // 外壁的层叠菌架与门楣灯光在暗处指向入口。
        for (int sign : new int[]{-1,1}) {
            int h = sign < 0 ? 6 : 8;
            for (int k = -1; k <= 1; k++) {
                plan.add(frame.at(sign*6,h,k),CAP.get());
                plan.add(frame.at(sign*6,h-1,k),GILLS.get());
            }
            plan.add(frame.at(sign*7,h,0),CAP.get());
        }
        plan.add(frame.at(0,1,0),MOONBELL.get());
        plan.add(frame.at(0,5,4),GILLS.get());
        // 沿三面树壁盘旋。每两格上升一格，三个拐角均留有完整的落脚块。
        for (int i = 0; i < 18; i++) {
            int u = i < 6 ? 3 : i < 12 ? 8-i : -3;
            int v = i < 6 ? 2-i : i < 12 ? -3 : i-14;
            var step = frame.at(u,1+i/2,v);
            if (i%2 == 0) {
                Direction heading = i < 6 ? front.getOpposite() : i < 12 ? frame.side.getOpposite() : front;
                plan.add(step,GLOAM_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING,heading));
            } else {
                plan.add(step,CAP.get());
            }
            if (i >= 2) plan.add(step.below(),i%4==3 ? GILLS.get() : DECAYED.get());
        }
        for (int u = -2; u <= 2; u++) {
            for (int v = 2; v <= 3; v++) plan.add(frame.at(u,9,v),GLOAM_PLANKS.get());
        }
        BlockPos cache = frame.at(1,10,3);
        plan.add(cache,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.UP));
        plan.add(frame.at(2,10,3),Blocks.LANTERN);
        if (!plan.place(level)) return false;
        RandomizableContainer.setBlockEntityLootTable(level,random,cache,CACHE);
        return true;
    }

    private record Frame(BlockPos origin, Direction front, Direction side) {
        BlockPos at(int x, int y, int z) {
            return origin.relative(side,x).relative(front,z).above(y);
        }
    }
}
