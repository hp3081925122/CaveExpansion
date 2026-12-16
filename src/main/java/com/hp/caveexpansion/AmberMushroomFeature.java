package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;

import static com.hp.caveexpansion.Caveexpansion.*;

final class AmberMushroomFeature extends FloorFeature {
    @Override
    boolean grow(WorldGenLevel level, BlockPos ground, RandomSource random) {
        int radius = 4 + random.nextInt(4);
        int height = radius + 5 + random.nextInt(6);
        double angle = random.nextDouble() * Math.PI * 2;
        int swayX = (int)Math.round(2*Math.cos(angle));
        int swayZ = (int)Math.round(2*Math.sin(angle));
        Plan plan = new Plan();
        // 菌柄基部的五条菌索沿坡面扎根，向上逐渐偏斜。
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                int d = x*x+z*z;
                if (d > 4) continue;
                BlockPos base = ground.offset(x,0,z);
                BlockPos soil = findGround(level,base,base.getY()+2,base.getY()-3);
                if (soil == null) return false;
                int top = d <= 1 ? 4 : 2 + random.nextInt(2);
                for (int y = soil.getY()+1; y <= base.getY()+top; y++) plan.add(base.atY(y),STIPE.get());
            }
        }
        BlockPos center = ground;
        for (int y = 4; y <= height; y++) {
            double bend = ForestTerrain.smooth((y-4.0)/(height-4));
            center = ground.offset((int)Math.round(bend*swayX),y,(int)Math.round(bend*swayZ));
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x*z == 0 || y >= height-2) plan.add(center.offset(x,0,z),STIPE.get());
                }
            }
            if (y == height/2 && radius >= 5) {
                cap(plan,center.offset(-swayX,0,-swayZ),2,angle+1.4,false);
            }
        }
        cap(plan,center,radius,angle,random.nextBoolean());
        return plan.place(level);
    }

    private static void cap(Plan plan, BlockPos center, int radius, double phase, boolean bell) {
        // 五瓣波浪边沿，菌盖与菌褶厚度分开计算，远看保留一圈深色伞缘。
        for (int x = -radius-1; x <= radius+1; x++) {
            for (int z = -radius-1; z <= radius+1; z++) {
                double angle = Math.atan2(z,x)+phase;
                double distance = Math.hypot(x,z);
                // 小伞边缘的扰动不能把相邻两列同时裁掉。拱高只由半径决定，相邻列最多差一格。
                double edge = radius + Math.min(1,radius/5.0)*(0.42*Math.sin(5*angle) + 0.26*Math.cos(3*angle));
                if (distance > edge) continue;
                double t = Math.min(1,distance/radius);
                int rise = (int)Math.round((bell ? 0.50 : 0.31)*radius*(1-t*t));
                int underside = rise-1;
                boolean rim = edge-distance < 0.9;
                boolean rib = Math.cos(12*angle) > 0.45;
                plan.add(center.offset(x,rise,z),CAP.get());
                plan.add(center.offset(x,underside,z),rim ? CAP.get() : GILLS.get());
                if (rim && bell || !rim && rib && distance > 1.5) {
                    plan.add(center.offset(x,underside-1,z),rim ? CAP.get() : GILLS.get());
                }
                if (distance <= 1.1) {
                    for (int y = 0; y < underside; y++) plan.add(center.offset(x,y,z),STIPE.get());
                }
            }
        }
    }
}
