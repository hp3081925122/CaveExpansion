package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import static com.hp.caveexpansion.Caveexpansion.*;

final class CrystalSpringFeature extends FloorFeature {
    @Override
    boolean grow(WorldGenLevel level, BlockPos ground, RandomSource random) {
        // 在地表上垒出完整石碗，水位固定。底部和四周都先做净空检查，避免切开其他地物。
        Plan plan = new Plan();
        double phase = random.nextDouble()*Math.PI*2;
        BlockPos[] soil = new BlockPos[121];
        double[] radius = new double[121];
        int y = ground.getY()+2;
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                int i = (x+5)*11 + z+5;
                double angle = Math.atan2(z,x)+phase;
                radius[i] = Math.hypot(x,z)+0.35*Math.sin(3*angle)+0.25*Math.cos(5*angle);
                if (radius[i] > 5.2) continue;
                var base = findGround(level,ground.offset(x,0,z),ground.getY()+3,ground.getY()-3);
                if (base == null || base.getY() < ForestTerrain.WATER_LINE) return false;
                soil[i] = base;
                if (radius[i] < 3.15) y = Math.max(y,base.getY()+2);
            }
        }
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                int i = (x+5)*11 + z+5;
                BlockPos base = soil[i];
                if (base == null) continue;
                double r = radius[i], angle = Math.atan2(z,x)+phase;
                BlockPos pos = base.atY(y);
                boolean basin = r < 3.15;
                int lip = r < 4.65 ? y : y-1;
                int spire = !basin && r < 4.6 && Math.cos(angle) > -0.2
                        ? (int)Math.round(2+1.5*Math.cos(angle*5)) + random.nextInt(3) : 0;
                int top = basin ? y-1 : lip+spire;
                for (int h = base.getY()+1; h <= top; h++) {
                    Block material = h < lip-1 ? Blocks.SMOOTH_BASALT : Blocks.CALCITE;
                    if (h == top && basin) {
                        material = x == 0 && z == 0 || random.nextInt(6) == 0 ? ALGAE.get() : Blocks.AMETHYST_BLOCK;
                    } else if (spire > 0 && h == top) {
                        material = random.nextInt(28) == 0 ? Blocks.BUDDING_AMETHYST : Blocks.AMETHYST_BLOCK;
                    }
                    plan.add(pos.atY(h),material);
                }
                if (basin) {
                    plan.add(pos,Blocks.WATER);
                } else if (spire > 0 && top > base.getY() && random.nextInt(3) != 0) {
                    plan.add(pos.atY(top+1),random.nextBoolean() ? Blocks.AMETHYST_CLUSTER : Blocks.LARGE_AMETHYST_BUD);
                }
            }
        }
        // 在低侧补上逐层收窄的方解石裙边，已有地物和积水保持原样。
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double angle = Math.atan2(dz,dx)+phase;
                double r = Math.hypot(dx,dz)+0.35*Math.sin(3*angle)+0.25*Math.cos(5*angle);
                if (r <= 5.2 || r > 6.85) continue;
                int step = y - (r > 6.15 ? 3 : 2);
                BlockPos base = findGround(level,ground.offset(dx,0,dz),step,step-2);
                if (base == null || base.getY() >= step || base.getY() < ForestTerrain.WATER_LINE) continue;
                if (!soft(level.getBlockState(base.above())) || !soft(level.getBlockState(base.atY(step)))) continue;
                for (int h = base.getY()+1; h <= step; h++) {
                    plan.add(base.atY(h),h == step ? Blocks.CALCITE : Blocks.SMOOTH_BASALT);
                }
            }
        }
        return plan.place(level);
    }
}
