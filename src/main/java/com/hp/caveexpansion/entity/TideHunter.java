package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

abstract class TideHunter extends SeaFoe {
    private Vec3 course = Vec3.ZERO;
    private int turn;

    TideHunter(EntityType<? extends TideHunter> type, Level level) {
        super(type, level);
    }

    static boolean hunt(EntityType<?> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        boolean shark = type == TideLife.SHARK.get();
        if (level.getDifficulty() == Difficulty.PEACEFUL || pos.getY() > -9
                || shark && (!(level instanceof Level world) || !OssuarySea.highTide(world))
                || !level.getBiome(pos).is(OSSUARY_SEA) || level.getBrightness(LightLayer.BLOCK, pos) > 6
                || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above()) || !level.isAreaLoaded(pos, 24)) return false;
        int below = 1;
        while (below <= 14 && level.isEmptyBlock(pos.below(below))) below++;
        if (below < (shark ? 5 : 3) || below > (shark ? 14 : 8) || random.nextInt(3) != 0) return false;
        // 空中每一层都能成为出生点，仅限制相邻个体会让漂进战场的鲨群不断得到补充。
        var player = level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 104, false);
        if (player == null) return false;
        int count = 0;
        var exclusion = new AABB(pos).inflate(21, 15, 21);
        for (var other : level.getEntitiesOfClass(TideHunter.class, player.getBoundingBox().inflate(106, 66, 106))) {
            if (exclusion.intersects(other.getBoundingBox())) return false;
            if (other.getType() == type && ++count >= 2) return false;
        }
        return true;
    }

    @Override boolean patrols() { return false; }
    @Override public boolean isNoGravity() { return true; }
    @Override protected void checkFallDamage(double fall, boolean ground, BlockState state, BlockPos pos) {}
    @Override public int getMaxSpawnClusterSize() { return 1; }

    void drift(double speed) {
        if (--turn <= 0 || horizontalCollision || verticalCollision) {
            turn = 36 + random.nextInt(43);
            float rotate = horizontalCollision ? 120 : 60;
            double dy = level().isEmptyBlock(blockPosition().below(3)) ? random.nextDouble() * 0.46 - 0.33 : 0.5;
            if (!level().isEmptyBlock(blockPosition().above(2))) dy = -0.5;
            course = Vec3.directionFromRotation(0, getYRot() + (random.nextBoolean() ? rotate : -rotate)).add(0, dy, 0);
        }
        glide(course, speed, 0.19);
    }

    void glide(Vec3 delta, double speed, double response) {
        Vec3 desired = delta.lengthSqr() > speed * speed ? delta.normalize().scale(speed) : delta;
        if (horizontalCollision) desired = desired.add(0, 0.17, 0);
        setDeltaMovement(getDeltaMovement().lerp(desired, response));
        if (delta.horizontalDistanceSqr() > 0.001) {
            float heading = (float)Mth.atan2(-delta.x, delta.z) * Mth.RAD_TO_DEG;
            setYRot(Mth.approachDegrees(getYRot(), heading, 15));
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
        }
    }
}
